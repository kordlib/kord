package dev.kord.rest.builder.component

import dev.kord.common.entity.ComponentType
import dev.kord.common.entity.DiscordChatComponent
import dev.kord.common.entity.DiscordCheckboxComponent
import dev.kord.common.entity.DiscordComponent
import dev.kord.common.entity.DiscordSelectComponent
import dev.kord.common.entity.DiscordSelectOption
import dev.kord.common.entity.MediaGalleryItem
import dev.kord.common.entity.SeparatorSpacingSize
import dev.kord.common.entity.ThumbnailSize
import dev.kord.common.entity.UnfurledMediaItem
import dev.kord.common.entity.optional.Optional
import dev.kord.common.entity.optional.OptionalBoolean
import dev.kord.common.entity.optional.OptionalInt
import dev.kord.common.entity.optional.delegate.delegate
import dev.kord.common.entity.optional.map
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

public class ThumbnailBuilder : AccessoryComponentBuilder {
    private var _url: Optional<String> = Optional.Missing()

    private var _description: Optional<String?> = Optional.Missing()

    private var _spoiler: OptionalBoolean = OptionalBoolean.Missing

    public var url: String? by ::_url.delegate()

    public var description: String? by ::_description.delegate()

    public var spoiler: Boolean? by ::_spoiler.delegate()

    public var size: ThumbnailSize? = null

    override fun build(): DiscordComponent = DiscordChatComponent(
        type = ComponentType.Thumbnail,
        media = _url.map { UnfurledMediaItem(it) },
        description = _description,
        spoiler = _spoiler,
        size = size?.value?.run { OptionalInt.Value(this) } ?: OptionalInt.Missing,
    )
}

public class MediaGalleryItemBuilder(public var url: String) {
    private var _description: Optional<String> = Optional.Missing()

    private var _spoiler: OptionalBoolean = OptionalBoolean.Missing

    public var description: String? by ::_description.delegate()

    public var spoiler: Boolean? by ::_spoiler.delegate()

    public fun build(): MediaGalleryItem = MediaGalleryItem(
        UnfurledMediaItem(url),
        _description,
        _spoiler,
    )
}

public class MediaGalleryBuilder : ContainerComponentBuilder {
    public val items: MutableList<MediaGalleryItemBuilder> = mutableListOf()

    public fun item(url: String, builder: MediaGalleryItemBuilder.() -> Unit = {}) {
        contract { callsInPlace(builder, InvocationKind.EXACTLY_ONCE) }
        items.add(MediaGalleryItemBuilder(url).apply(builder))
    }

    override fun build(): DiscordComponent = DiscordChatComponent(
        type = ComponentType.MediaGallery,
        items = Optional(items.map { it.build() }),
    )
}

public class SeparatorBuilder : ContainerComponentBuilder {
    private var _spacing: Optional<SeparatorSpacingSize> = Optional.Missing()
private var _divider: OptionalBoolean = OptionalBoolean.Missing

public var divider: Boolean? by ::_divider.delegate()
    public var spacing: SeparatorSpacingSize? by ::_spacing.delegate()

    override fun build(): DiscordComponent = DiscordChatComponent(
        type = ComponentType.Separator,
        spacing = _spacing,
        divider = _divider,
    )
}

public class FileBuilder : ContainerComponentBuilder {
    private var _url: Optional<String> = Optional.Missing()

    private var _spoiler: OptionalBoolean = OptionalBoolean.Missing

    public var url: String? by ::_url.delegate()

    public var spoiler: Boolean? by ::_spoiler.delegate()

    override fun build(): DiscordComponent = DiscordChatComponent(
        type = ComponentType.File,
        file = _url.map { UnfurledMediaItem(it) },
        spoiler = _spoiler
    )
}

public class FileUploadBuilder(public val customId: String) : ContainerComponentBuilder {
    private var _minValues: OptionalInt = OptionalInt.Missing
    private var _maxValues: OptionalInt = OptionalInt.Missing
    private var _required: OptionalBoolean = OptionalBoolean.Missing
    private var _fileTypes: Optional<List<String>> = Optional.Missing()

    public var minValues: Int? by ::_minValues.delegate()

    public var maxValues: Int? by ::_maxValues.delegate()

    public var required: Boolean? by ::_required.delegate()

    public var fileTypes: List<String>? by ::_fileTypes.delegate()

    override fun build(): DiscordComponent = DiscordSelectComponent(
        type = ComponentType.FileUpload,
        customId = Optional(customId),
        minValues = _minValues,
        maxValues = _maxValues,
        required = _required,
        fileTypes = _fileTypes,
    )
}

public class RadioGroupBuilder(public val customId: String) : ContainerComponentBuilder {
    private var _options: Optional<List<DiscordSelectOption>> = Optional.Missing()
    private var _required: OptionalBoolean = OptionalBoolean.Missing

    public var options: List<DiscordSelectOption>? by ::_options.delegate()

    public var required: Boolean? by ::_required.delegate()

    override fun build() : DiscordComponent = DiscordChatComponent(
        type = ComponentType.RadioGroup,
        customId = Optional(customId),
        options = _options,
        required = _required
    )
}

public class CheckboxGroupBuilder(public val customId: String) : ContainerComponentBuilder {
    private var _options: Optional<List<DiscordSelectOption>> = Optional.Missing()
    private var _minValues: OptionalInt = OptionalInt.Missing
    private var _maxValues: OptionalInt = OptionalInt.Missing
    private var _required: OptionalBoolean = OptionalBoolean.Missing

    public var options: List<DiscordSelectOption>? by ::_options.delegate()

    public var minValues: Int? by ::_minValues.delegate()

    public var maxValues: Int? by ::_maxValues.delegate()

    public var required: Boolean? by ::_required.delegate()

    override fun build(): DiscordComponent = DiscordSelectComponent(
        type = ComponentType.CheckboxGroup,
        customId = Optional(customId),
        options = _options,
        minValues = _minValues,
        maxValues = _maxValues,
        required = _required
    )
}

public class CheckboxBuilder(public val customId: String) : ContainerComponentBuilder {
    private var _default: OptionalBoolean = OptionalBoolean.Missing

    public var default: Boolean? by ::_default.delegate()

    override fun build(): DiscordComponent = DiscordCheckboxComponent(
        type = ComponentType.Checkbox,
        customId = Optional(customId),
        default = _default
    )
}

