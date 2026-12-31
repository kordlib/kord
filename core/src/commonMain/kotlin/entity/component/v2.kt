package dev.kord.core.entity.component

import dev.kord.common.entity.ComponentType
import dev.kord.common.entity.MediaGalleryItem
import dev.kord.common.entity.SeparatorSpacingSize
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.ThumbnailSize
import dev.kord.common.entity.optional.map
import dev.kord.common.entity.optional.mapList
import dev.kord.common.entity.optional.orEmpty
import dev.kord.common.entity.optional.value
import dev.kord.core.cache.data.ChatComponentData
import dev.kord.core.cache.data.CheckboxComponentData
import dev.kord.core.cache.data.ComponentData
import dev.kord.core.cache.data.LabelComponentData
import dev.kord.core.cache.data.SelectComponentData
import dev.kord.rest.builder.component.SelectMenuBuilder
import kotlin.collections.map
import dev.kord.common.entity.UnfurledMediaItem as UnfurledMediaItemData

/**
 * A component which can be an [accessory][SectionComponent.accessory].
 */
public sealed interface AccessoryComponent : Component

internal fun AccessoryComponent(data: ChatComponentData): AccessoryComponent = when (data.type) {
    is ComponentType.Button -> ButtonComponent(data)
    is ComponentType.Thumbnail -> ThumbnailComponent(data)
    else -> error("Unknown accessory component: ${data.type}")
}

/**
 * Representation of an unfurled media item.
 */
public class UnfurledMediaItem(private val data: UnfurledMediaItemData) {
    public val url: String get() = data.url
    public val proxyUrl: String? get() = data.proxyUrl.value
    public val height: Int? get() = data.height.value
    public val width: Int? get() = data.width.value
    public val contentType: String? get() = data.contentType.value
    public val attachmentId: Snowflake? get() = data.attachmentId.value
}

/**
 * 	Container to display text alongside an accessory component.
 */
public class SectionComponent(override val data: ChatComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.Section

    /**
     * One to three [text components][TextDisplayComponent].
     */
    public val components: List<TextDisplayComponent>
        get() = data.components.mapList { TextDisplayComponent(it as ChatComponentData) }.orEmpty()

    /**
     * 	A thumbnail or a button component, with a future possibility of adding more compatible components.
     */
    public val accessory: AccessoryComponent?
        get() = data.accessory.map { AccessoryComponent(it) }.value

}

/**
 * A Text Display is a top-level content component that allows you to add text to your message formatted with markdown and mention users and roles.
 * This is similar to the content field of a message, but allows you to add multiple text components, controlling the layout of your message.
 */
public class TextDisplayComponent(override val data: ChatComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.TextDisplay

    /**
     * Text that will be displayed similar to a message (supports Markdown)
     */
    public val content: String
        get() = data.content.value!!

}

/**
 * A Thumbnail is a content component that is a small image only usable as an accessory in a [section][SectionComponent].
 */
public class ThumbnailComponent(override val data: ChatComponentData) : AccessoryComponent {

    override val type: ComponentType
        get() = ComponentType.Thumbnail

    /**
     * The url of the image
     */
    public val url: UnfurledMediaItem = UnfurledMediaItem(data.image.value!!)

    /**
     * 	Alt text for the media.
     */
    public val description: String?
        get() = data.description.value

    /**
     * Whether the thumbnail should be a spoiler (or blurred out).
     */
    public val spoiler: Boolean
        get() = data.spoiler.discordBoolean

    /**
     * Size of the thumbnail. Defaults to [ThumbnailSize.LargeResponsive].
     */
    public val size: ThumbnailSize?
        get() = data.size.value?.run { ThumbnailSize.from(this) }

}

/**
 * A Media Gallery is a top-level content component that allows you to display 1-10 media attachments in an organized gallery format.
 * Each item can have optional descriptions and can be marked as spoilers.
 */
public class MediaGalleryComponent(override val data: ChatComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.MediaGallery

    /**
     * 	1 to 10 media gallery items.
     */
    public val items: List<MediaGalleryItem>
        get() = data.items.orEmpty()

}

/**
 * A File is a top-level component that allows you to display an uploaded file as an attachment to the message and reference it in the component.
 * Each file component can only display 1 attached file, but you can upload multiple files and add them to different file components within your payload.
 * This is similar to the embeds field of a message but allows you to control the layout of your message by using this anywhere as a component
 */
public class FileComponent(override val data: ChatComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.File

    /**
     * The file.
     */
    public val url: UnfurledMediaItem
        get() = UnfurledMediaItem(data.file.value!!)

    /**
     * Whether the media should be a spoiler (or blurred out).
     */
    public val spoiler: Boolean
        get() = data.spoiler.discordBoolean

    /**
     * The filename, always returned by the API.
     */
    public val name: String
        get() = data.name.value!!

    /**
     * The file size in bytes, always returned by the API.
     */
    public val size: Int
        get() = data.size.value!!

}

/**
 * A Container is a top-level layout component that holds up to 10 components.
 * Containers are visually distinct from surrounding components and have an optional customizable color bar.
 */
public class ContainerComponent(override val data: ChatComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.Container

    /**
     * Up to 10 components.
     */
    public val components: List<Component>
        get() = data.components.mapList { Component(it) }.orEmpty()

}

/**
 * A Separator is a top-level layout component that adds vertical padding and visual division between other components.
 */
public class SeparatorComponent(override val data: ChatComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.Separator

    /**
     * 	Whether a visual divider should be displayed in the component.
     */
    public val divider: Boolean
        get() = data.divider.discordBoolean

    /**
     * Size of separator padding.
     */
    public val spacing: SeparatorSpacingSize?
        get() = data.spacing.value

}

public class LabelComponent(override val data: LabelComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.Label

    /** The label text; max 45 characters. */
    public val label: String
        get() = data.label.value!!

    /** An optional description text for the label; max 100 characters. */
    public val description: String?
        get() = data.description.value

    /** The component within the label. Cannot be null. */
    public val component: ComponentData
        get() = data.component.value!!
}

public class FileUploadComponent(override val data: SelectComponentData) : Component {

    override val type: ComponentType
        get() = ComponentType.FileUpload

    /** ID for the file upload; 1-100 characters. */
    public val customId: String
        get() = data.customId.value!!

    /** Minimum number of items that must be uploaded (defaults to 1); min 0, max 10. */
    public val minValues: Int?
        get() = data.minValues.value

    /** Maximum number of items that can be uploaded (defaults to 1); max 10. */
    public val maxValues: Int?
        get() = data.maxValues.value

    /** whether the file upload requires files to be uploaded before submitting the modal (defaults to `true`). */
    public val required: Boolean
        get() = data.required.discordBoolean

    /**
     * Allowed file extensions. Empty list means file extension goes unchecked.
     * See https://docs.discord.com/developers/reference#file-type-filtering.
     */
    public val fileTypes: List<String>
        get() = data.fileTypes.orEmpty()

    /**
     * The selected values, the expected range should between 0 and 25.
     *
     * @see SelectMenuBuilder.allowedValues
     */
    public val valueIds: List<Snowflake> get() = data.values.orEmpty().map { Snowflake(it) }
}

public class RadioGroupComponent(override val data: ChatComponentData) : Component {
    override val type: ComponentType
        get() = ComponentType.RadioGroup

    /** ID for the radio group; 1-100 characters. */
    public val customId: String
        get() = data.customId.value!!

    /** The list of options to show; min 2, max 10 */
    public val options: List<SelectOption>
        get() = data.options.mapList { SelectOption(it) }.orEmpty()

    /** whether a selection is required to submit the modal (defaults to `true`). */
    public val required: Boolean
        get() = data.required.discordBoolean

    /** The value of the selected option, or `null` if no option is selected. */
    public val value: String?
        get() = data.value.value
}

public class CheckboxGroupComponent(override val data: SelectComponentData) : Component {
    override val type: ComponentType
        get() = ComponentType.CheckboxGroup

    /** ID for the checkbox group; 1-100 characters. */
    public val customId: String
        get() = data.customId.value!!

    /** The list of options to show; min 1, max 10 */
    public val options: List<SelectOption>
        get() = data.options.mapList { SelectOption(it) }.orEmpty()

    /**
     * Minimum number of items that must be chosen (defaults to 1); min 0, max 10. If set to 0 `required`
     * must be `false`.
     */
    public val minValues: Int?
        get() = data.minValues.value

    /** Maximum number of items that can be chosen; min 1, max 10. (defaults to the number of options) */
    public val maxValues: Int?
        get() = data.maxValues.value

    /** Whether selecting within the group is required (defaults to `true`). */
    public val required: Boolean
        get() = data.required.discordBoolean

    /** The values of the selected options, or an empty array if no options are selected. */
    public val values: List<String>
        get() = data.values.value.orEmpty()
}

public class CheckboxComponent(override val data: CheckboxComponentData) : Component {
    override val type: ComponentType
        get() = ComponentType.Checkbox

    /** ID for the checkbox; 1-100 characters. */
    public val customId: String
        get() = data.customId.value!!

    /** Whether the checkbox is selected by default. */
    public val default: Boolean
        get() = data.default.discordBoolean

    /** The state of the checkbox (`true` if checked, `false` if unchecked). */
    public val value: Boolean
        get() = when (data.value.value) {
            "true" -> true
            "false" -> false
            else -> false
        }
}
