package dev.kord.rest.request

import dev.kord.common.http.httpEngine
import dev.kord.rest.json.response.DiscordErrorResponse
import dev.kord.rest.ratelimit.*
import dev.kord.rest.route.optional
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.http.content.*
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal val jsonDefault = Json {
    encodeDefaults = false
    allowStructuredMapKeys = true
    ignoreUnknownKeys = true
    isLenient = true
}

/**
 * A [RequestHandler] that uses ktor's [HttpClient][client] to execute requests and accepts a [requestRateLimiter]
 * to schedule requests.
 *
 * @param client A [HttpClient] configured with the required headers for identification.
 * @param clock A [Clock] to calculate bucket reset times, exposed for testing.
 * @param parser Serializer used to parse payloads.
 */
public class KtorRequestHandler(
    private val client: HttpClient,
    private val requestRateLimiter: RequestRateLimiter = ExclusionRequestRateLimiter(),
    private val clock: Clock = Clock.System,
    private val parser: Json = jsonDefault,
    override val token: String
) : RequestHandler {
    private val logger = KotlinLogging.logger("[R]:[KTOR]:[${requestRateLimiter::class.simpleName}]")

    override tailrec suspend fun <B : Any, R> handle(request: Request<B, R>): R {
        val (response, body) = requestRateLimiter.consume(request) {
            val httpRequest = client.createRequest(request)
            val response = httpRequest.execute()

            // Read the body once so it is available to both the rate limiter and the response mapping
            val body = response.bodyAsText()
            it.complete(RequestResponse.from(response, body, clock))

            response to body
        }

        return when {
            response.isRateLimit -> {
                logger.debug { response.logString(body) }
                handle(request)
            }
            response.isError -> {
                logger.debug { response.logString(body) }
                val discordError =
                    if (response.contentType() == ContentType.Application.Json)
                        DiscordErrorResponse.serializer().optional.deserialize(parser, body)
                    else null
                throw when(response.status){
                    HttpStatusCode.BadRequest -> BadRequestKtorRequestException(response, request, discordError)
                    HttpStatusCode.Forbidden -> ForbiddenKtorRequestException(response, request, discordError)
                    HttpStatusCode.NotFound -> NotFoundKtorRequestException(response, request, discordError)
                    HttpStatusCode.InternalServerError -> ServerErrorKtorRequestException(response, request, discordError)
                    else -> KtorRequestException(response, request, discordError)
                }
            }
            else -> {
                logger.debug { response.logString(body) }
                request.route.mapper.deserialize(parser, body)
            }
        }
    }

    private suspend fun <B : Any, R> HttpClient.createRequest(request: Request<B, R>) = prepareRequest {
        method = request.route.method
        headers.appendAll(request.headers)

        url {
            url.takeFrom(request.baseUrl)
            encodedPath += request.path
            parameters.appendAll(request.parameters)
        }

        when (request) {
            is JsonRequest -> run {
                val requestBody = request.body ?: return@run
                val json = parser.encodeToString(requestBody.strategy, requestBody.body)
                logger.debug { request.logString(json) }
                setBody(TextContent(json, ContentType.Application.Json))
            }
            is MultipartRequest -> {
                val content = request.data
                setBody(MultiPartFormDataContent(content))
                logger.debug {
                    val json = content.filterIsInstance<PartData.FormItem>()
                        .firstOrNull { it.name == "payload_json" }?.value
                    request.logString(json ?: "")
                }
            }
        }

    }
}


public fun KtorRequestHandler(
    token: String,
    requestRateLimiter: RequestRateLimiter = ExclusionRequestRateLimiter(),
    clock: Clock = Clock.System,
    parser: Json = jsonDefault,
): KtorRequestHandler {
    val client = HttpClient(httpEngine()) {
        expectSuccess = false
    }
    return KtorRequestHandler(client, requestRateLimiter, clock, parser, token)
}

public fun RequestResponse.Companion.from(response: HttpResponse, clock: Clock): RequestResponse {
    val bucket = response.bucket
    val rateLimit = run {
        val total = Total(response.rateLimitTotal ?: return@run null)
        val remaining = Remaining(response.rateLimitRemaining ?: return@run null)
        RateLimit(total, remaining)
    }

    val reset = Reset(response.channelResetPoint(clock))

    return when {
        response.isGlobalRateLimit -> RequestResponse.GlobalRateLimit(bucket, rateLimit, reset)
        response.isRateLimit -> RequestResponse.BucketRateLimit(
            bucket
                ?: BucketKey("missing"), rateLimit, reset
        )
        response.isError -> RequestResponse.Error
        else -> RequestResponse.Accepted(bucket, rateLimit, reset)
    }
}

/**
 * Builds a [RequestResponse] taking the 429 body's `retry_after` into account.
 *
 * For rate limit responses, Discord reports the actual wait time in the body's `retry_after` field, which can be far
 * longer than the `X-RateLimit-Reset-After` header (resource-scoped limits in particular). Scheduling by the header
 * alone retries well before the limit is lifted, so the two sources are compared and the later reset wins.
 */
public fun RequestResponse.Companion.from(response: HttpResponse, body: String, clock: Clock): RequestResponse {
    val base = from(response, clock)
    if (!response.isRateLimit) return base

    val declared = base.reset
    val fromBody = bodyRetryAfter(body)?.let { clock.now().plus(it) } ?: return base
    val reset = if (declared != null && declared.value >= fromBody) declared else Reset(fromBody)

    return when (base) {
        is RequestResponse.GlobalRateLimit -> base.copy(reset = reset)
        is RequestResponse.BucketRateLimit -> base.copy(reset = reset)
        else -> base
    }
}

private fun bodyRetryAfter(body: String): Duration? {
    val json = try {
        Json.parseToJsonElement(body).jsonObject
    } catch (_: Exception) {
        return null
    }
    val retryAfter = json["retry_after"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return null
    return retryAfter.seconds
}
