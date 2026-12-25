package dev.kord.core.cache.data

import dev.kord.common.entity.*
import dev.kord.common.entity.optional.Optional
import dev.kord.common.entity.optional.mapList
import kotlinx.serialization.Serializable
import kotlin.time.Instant


@Serializable
public data class MessageSnapshotDataInner(
    val content: String,
    val timestamp: Instant,
    val editedTimestamp: Instant?,
    val mentions: List<Snowflake>,
    val mentionRoles: Optional<List<Snowflake>> = Optional.Missing(),
    val attachments: List<AttachmentData>,
    val embeds: List<EmbedData>,
    val type: MessageType,
    val flags: Optional<MessageFlags> = Optional.Missing(),
    val stickers: Optional<List<StickerItemData>> = Optional.Missing(),
    val components: Optional<List<ComponentData>> = Optional.Missing()
) {
    public companion object {
        public fun from(
            snapshotInner: DiscordMessageSnapshotInner
        ): MessageSnapshotDataInner = with(snapshotInner) {
            MessageSnapshotDataInner(
                content = content,
                timestamp = timestamp,
                editedTimestamp = editedTimestamp,
                mentions = mentions.map { it.id },
                mentionRoles = mentionRoles,
                attachments = attachments.map { AttachmentData.from(it) },
                embeds = embeds.map { EmbedData.from(it) },
                type = type,
                flags = flags,
                stickers = stickers.mapList { StickerItemData.from(it) },
                components = components.mapList { ComponentData.from(it) }
            )
        }
    }
}

@Serializable
public data class MessageSnapshotData(val message: MessageSnapshotDataInner) {
    public companion object {
        public fun from(snapshot: DiscordMessageSnapshot): MessageSnapshotData =
            MessageSnapshotData(MessageSnapshotDataInner.from(snapshot.message))
    }
}
