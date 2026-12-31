// THIS FILE IS AUTO-GENERATED, DO NOT EDIT!
@file:Suppress(names = ["IncorrectFormatting", "ReplaceArrayOfWithLiteral", "SpellCheckingInspection", "GrazieInspection"])

package dev.kord.common.entity

import kotlin.LazyThreadSafetyMode.PUBLICATION
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Size of a [thumbnail][dev.kord.common.entity.ComponentType.Thumbnail].
 *
 * See [ThumbnailSize]s in the [Discord Developer Documentation](https://docs.discord.com/developers/components/reference#thumbnail-thumbnail-sizes).
 */
@Serializable(with = ThumbnailSize.Serializer::class)
public sealed class ThumbnailSize(
    /**
     * The raw value used by Discord.
     */
    public val `value`: Int,
) {
    final override fun equals(other: Any?): Boolean = this === other || (other is ThumbnailSize && this.value == other.value)

    final override fun hashCode(): Int = value.hashCode()

    final override fun toString(): String = if (this is Unknown) "ThumbnailSize.Unknown(value=$value)" else "ThumbnailSize.${this::class.simpleName}"

    /**
     * An unknown [ThumbnailSize].
     *
     * This is used as a fallback for [ThumbnailSize]s that haven't been added to Kord yet.
     */
    public class Unknown internal constructor(
        `value`: Int,
    ) : ThumbnailSize(value)

    public object LargeResponsive : ThumbnailSize(0)

    public object Large : ThumbnailSize(1)

    public object MediumResponsive : ThumbnailSize(2)

    public object Medium : ThumbnailSize(3)

    public object Small : ThumbnailSize(4)

    internal object Serializer : KSerializer<ThumbnailSize> {
        override val descriptor: SerialDescriptor =
                PrimitiveSerialDescriptor("dev.kord.common.entity.ThumbnailSize", PrimitiveKind.INT)

        override fun serialize(encoder: Encoder, `value`: ThumbnailSize) {
            encoder.encodeInt(value.value)
        }

        override fun deserialize(decoder: Decoder): ThumbnailSize = from(decoder.decodeInt())
    }

    public companion object {
        /**
         * A [List] of all known [ThumbnailSize]s.
         */
        public val entries: List<ThumbnailSize> by lazy(mode = PUBLICATION) {
            listOf(
                LargeResponsive,
                Large,
                MediumResponsive,
                Medium,
                Small,
            )
        }

        /**
         * Returns an instance of [ThumbnailSize] with [ThumbnailSize.value] equal to the specified [value].
         */
        public fun from(`value`: Int): ThumbnailSize = when (value) {
            0 -> LargeResponsive
            1 -> Large
            2 -> MediumResponsive
            3 -> Medium
            4 -> Small
            else -> Unknown(value)
        }
    }
}
