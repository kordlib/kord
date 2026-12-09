package dev.kord.core.gateway.handler

import dev.kord.cache.api.DataCache
import dev.kord.cache.api.put
import dev.kord.cache.api.putAll
import dev.kord.cache.api.query
import dev.kord.common.entity.DiscordGuild
import dev.kord.common.entity.optional.optionalSnowflake
import dev.kord.common.entity.optional.orEmpty
import dev.kord.core.Kord
import dev.kord.core.cache.data.*
import dev.kord.core.cache.idEq
import dev.kord.core.entity.*
import dev.kord.core.event.guild.*
import dev.kord.core.event.role.RoleCreateEvent
import dev.kord.core.event.role.RoleDeleteEvent
import dev.kord.core.event.role.RoleUpdateEvent
import dev.kord.core.event.user.PresenceUpdateEvent
import dev.kord.gateway.*
import dev.kord.gateway.SoundboardSounds
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toSet
import dev.kord.core.event.Event as CoreEvent
import dev.kord.core.event.guild.SoundboardSounds as CoreSoundboardSounds

internal class GuildEventHandler : BaseGatewayEventHandler() {

    override suspend fun handle(event: Event, shard: Int, kord: Kord, context: LazyContext?): CoreEvent? =
        when (event) {
            is GuildAuditLogEntryCreate -> handle(event, shard, kord, context)
            is GuildCreate -> handle(event, shard, kord, context)
            is GuildUpdate -> handle(event, shard, kord, context)
            is GuildDelete -> handle(event, shard, kord, context)
            is GuildBanAdd -> handle(event, shard, kord, context)
            is GuildBanRemove -> handle(event, shard, kord, context)
            is GuildEmojisUpdate -> handle(event, shard, kord, context)
            is GuildIntegrationsUpdate -> handle(event, shard, kord, context)
            is IntegrationCreate -> handle(event, shard, kord, context)
            is IntegrationUpdate -> handle(event, shard, kord, context)
            is IntegrationDelete -> handle(event, shard, kord, context)
            is GuildMemberAdd -> handle(event, shard, kord, context)
            is GuildMemberRemove -> handle(event, shard, kord, context)
            is GuildMemberUpdate -> handle(event, shard, kord, context)
            is GuildRoleCreate -> handle(event, shard, kord, context)
            is GuildRoleUpdate -> handle(event, shard, kord, context)
            is GuildRoleDelete -> handle(event, shard, kord, context)
            is GuildMembersChunk -> handle(event, shard, kord, context)
            is GuildScheduledEventCreate -> handle(event, shard, kord, context)
            is GuildScheduledEventUpdate -> handle(event, shard, kord, context)
            is GuildScheduledEventDelete -> handle(event, shard, kord, context)
            is GuildScheduledEventUserAdd -> handle(event, shard, kord, context)
            is GuildScheduledEventUserRemove -> handle(event, shard, kord, context)
            is GuildSoundboardSoundCreate -> handle(event, shard, kord, context)
            is GuildSoundboardSoundsUpdate -> handle(event, shard, kord, context)
            is GuildSoundboardSoundUpdate -> handle(event, shard, kord, context)
            is GuildSoundboardSoundDelete -> handle(event, shard, kord, context)
            is StageInstanceCreate -> handle(event, shard, kord, context)
            is StageInstanceUpdate -> handle(event, shard, kord, context)
            is StageInstanceDelete -> handle(event, shard, kord, context)
            is SoundboardSounds -> handle(event, shard, kord, context)
            is PresenceUpdate -> handle(event, shard, kord, context)
            is InviteCreate -> handle(event, shard, kord, context)
            is InviteDelete -> handle(event, shard, kord, context)
            else -> null
        }

    private suspend fun DiscordGuild.cache(cache: DataCache) {
        for (member in members.orEmpty()) {
            cache.put(MemberData.from(member.user.value!!.id, id, member))
            cache.put(UserData.from(member.user.value!!))
        }

        for (role in roles) {
            cache.put(RoleData.from(id, role))
        }

        for (channel in channels.orEmpty()) {
            cache.put(ChannelData.from(channel.copy(guildId = this.id.optionalSnowflake()))) //guild id always empty
        }

        for (thread in threads.orEmpty()) {
            cache.put(ChannelData.from(thread.copy(guildId = this.id.optionalSnowflake()))) //guild id always empty
        }

        for (presence in presences.orEmpty()) {
            cache.put(PresenceData.from(id, presence))
        }

        for (voiceState in voiceStates.orEmpty()) {
            cache.put(VoiceStateData.from(id, voiceState))
        }

        for (emoji in emojis) {
            cache.put(EmojiData.from(id, emoji.id!!, emoji))
        }
    }

    private suspend fun handle(
        event: GuildAuditLogEntryCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?
    ): GuildAuditLogEntryCreateEvent {
        val entry = AuditLogEntry(event.entry, kord)
        return GuildAuditLogEntryCreateEvent(entry, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildCreateEvent {
        val data = GuildData.from(event.guild)
        kord.cache.put(data)
        event.guild.cache(kord.cache)

        return GuildCreateEvent(Guild(data, kord), shard, context?.get())
    }

    private suspend fun handle(
        event: GuildUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildUpdateEvent {
        val data = GuildData.from(event.guild)
        val old = kord.cache.query { idEq(GuildData::id, event.guild.id) }.singleOrNull()
        kord.cache.put(data)
        event.guild.cache(kord.cache)

        return GuildUpdateEvent(Guild(data, kord), old?.let { Guild(it, kord) }, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildDelete,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildDeleteEvent = with(event.guild) {
        val query = kord.cache.query { idEq(GuildData::id, id) }

        val old = query.asFlow().map { Guild(it, kord) }.singleOrNull()
        query.remove()

        GuildDeleteEvent(id, unavailable.orElse(false), old, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildBanAdd,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): BanAddEvent =
        with(event.ban) {
            val data = UserData.from(user)
            kord.cache.put(user)
            val user = User(data, kord)

            BanAddEvent(user, guildId, shard, context?.get())
        }

    private suspend fun handle(
        event: GuildBanRemove,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): BanRemoveEvent = with(event.ban) {
        val data = UserData.from(user)
        kord.cache.put(user)
        val user = User(data, kord)

        BanRemoveEvent(user, guildId, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildEmojisUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): EmojisUpdateEvent =
        with(event.emoji) {

            val data = emojis.map { EmojiData.from(guildId, it.id!!, it) }
            val old = kord.cache.query { idEq(EmojiData::guildId, guildId) }.asFlow().map {
                GuildEmoji(it, kord)
            }.toSet()
            kord.cache.putAll(data)

            val emojis = data.map { GuildEmoji(it, kord) }

            kord.cache.query { idEq(GuildData::id, guildId) }.update {
                it.copy(emojis = emojis.map { emoji -> emoji.id })
            }

            EmojisUpdateEvent(guildId, emojis.toSet(), old, kord, shard, context?.get())
        }

    private suspend fun handle(
        event: IntegrationCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): IntegrationCreateEvent {
        val integration = event.integration
        val data = IntegrationData.from(integration.guildId.value!!, integration)
        return IntegrationCreateEvent(Integration(data, kord), kord, shard, context?.get())
    }

    private suspend fun handle(
        event: IntegrationUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?
    ): IntegrationUpdateEvent {
        val integration = event.integration
        val data = IntegrationData.from(integration.guildId.value!!, integration)
        return IntegrationUpdateEvent(Integration(data, kord), kord, shard, context?.get())
    }

    private suspend fun handle(
        event: IntegrationDelete,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): IntegrationDeleteEvent {
        val integration = event.integration
        return IntegrationDeleteEvent(integration.id, integration.guildId, integration.applicationId.value, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildIntegrationsUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): IntegrationsUpdateEvent {
        return IntegrationsUpdateEvent(event.integrations.guildId, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildMemberAdd,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): MemberJoinEvent = with(event.member) {
        val userData = UserData.from(user.value!!)
        val memberData = MemberData.from(user.value!!.id, event.member)

        kord.cache.put(userData)
        kord.cache.put(memberData)

        val member = Member(memberData, userData, kord)

        MemberJoinEvent(member, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildMemberRemove,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): MemberLeaveEvent =
        with(event.member) {
            val userData = UserData.from(user)

            val oldData = kord.cache.query {
                idEq(MemberData::userId, userData.id)
                idEq(MemberData::guildId, guildId)
            }.singleOrNull()

            // only this guild's membership is gone; the user record is shared by every guild the user is in, so it
            // can only be dropped once no other cached membership remains
            kord.cache.query {
                idEq(MemberData::userId, userData.id)
                idEq(MemberData::guildId, guildId)
            }.remove()

            val isLastMembership = kord.cache.query {
                idEq(MemberData::userId, userData.id)
            }.asFlow().firstOrNull() == null

            if (isLastMembership) {
                kord.cache.query { idEq(UserData::id, userData.id) }.remove()
            }

            val user = User(userData, kord)
            val old = oldData?.let { Member(it, userData, kord) }

            MemberLeaveEvent(user, old, guildId, shard, context?.get())
        }

    private suspend fun handle(
        event: GuildMemberUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): MemberUpdateEvent =
        with(event.member) {
            val userData = UserData.from(user)
            kord.cache.put(userData)

            val query = kord.cache.query {
                idEq(MemberData::userId, userData.id)
                idEq(MemberData::guildId, guildId)
            }
            val old = query.asFlow().map { Member(it, userData, kord) }.singleOrNull()

            val new = Member(MemberData.from(this), userData, kord)
            kord.cache.put(new.memberData)

            MemberUpdateEvent(new, old, kord, shard, context?.get())
        }

    private suspend fun handle(
        event: GuildRoleCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): RoleCreateEvent {
        val data = RoleData.from(event.role)
        kord.cache.put(data)

        return RoleCreateEvent(Role(data, kord), shard, context?.get())
    }

    private suspend fun handle(
        event: GuildRoleUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): RoleUpdateEvent {
        val data = RoleData.from(event.role)

        val oldData = kord.cache.query {
            idEq(RoleData::id, data.id)
            idEq(RoleData::guildId, data.guildId) // TODO("Is this worth keeping?")
        }.singleOrNull()

        val old = oldData?.let { Role(it, kord) }
        kord.cache.put(data)

        return RoleUpdateEvent(Role(data, kord), old, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildRoleDelete,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): RoleDeleteEvent = with(event.role) {
        val query = kord.cache.query { idEq(RoleData::id, event.role.id) }

        val old = run {
            val data = query.singleOrNull() ?: return@run null
            Role(data, kord)
        }

        query.remove()

        RoleDeleteEvent(guildId, id, old, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildMembersChunk,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): MembersChunkEvent = with(event.data) {
        val presences = presences.orEmpty().map { PresenceData.from(guildId, it) }
        kord.cache.putAll(presences)

        members.map { member ->
            val memberData = MemberData.from(member.user.value!!.id, guildId, member)
            kord.cache.put(memberData)
            val userData = UserData.from(member.user.value!!)
            kord.cache.put(userData)
        }

        MembersChunkEvent(MembersChunkData.from(this), kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildScheduledEventCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildScheduledEventCreateEvent {
        val eventData = GuildScheduledEventData.from(event.event)
        kord.cache.put(eventData)
        val scheduledEvent = GuildScheduledEvent(eventData, kord)

        return GuildScheduledEventCreateEvent(scheduledEvent, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildScheduledEventUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildScheduledEventUpdateEvent {
        val eventData = GuildScheduledEventData.from(event.event)
        val oldData = kord.cache.query {
            idEq(GuildScheduledEventData::id, event.event.id)
        }.singleOrNull()
        val old = oldData?.let { GuildScheduledEvent(it, kord) }
        kord.cache.put(eventData)
        val scheduledEvent = GuildScheduledEvent(eventData, kord)

        return GuildScheduledEventUpdateEvent(scheduledEvent, old, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildScheduledEventDelete,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildScheduledEventDeleteEvent {
        val query = kord.cache.query {
            idEq(GuildScheduledEvent::id, event.event.id)
        }
        query.remove()

        val eventData = GuildScheduledEventData.from(event.event)
        val scheduledEvent = GuildScheduledEvent(eventData, kord)

        return GuildScheduledEventDeleteEvent(scheduledEvent, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildScheduledEventUserAdd,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildScheduledEventUserAddEvent = with(event.data) {
        GuildScheduledEventUserAddEvent(
            guildScheduledEventId,
            userId,
            guildId,
            kord,
            shard,
            context?.get(),
        )
    }

    private suspend fun handle(
        event: GuildScheduledEventUserRemove,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): GuildScheduledEventUserRemoveEvent = with(event.data) {
        GuildScheduledEventUserRemoveEvent(
            guildScheduledEventId,
            userId,
            guildId,
            kord,
            shard,
            context?.get(),
        )
    }

    private suspend fun handle(
        event: PresenceUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): PresenceUpdateEvent =
        with(event.presence) {
            val data = PresenceData.from(this.guildId.value!!, this)

            val old = kord.cache.query { idEq(PresenceData::id, data.id) }
                .asFlow().map { Presence(it, kord) }.singleOrNull()

            kord.cache.put(data)
            val new = Presence(data, kord)

            val user = kord.cache
                .query { idEq(UserData::id, event.presence.user.id) }
                .singleOrNull()
                ?.let { User(it, kord) }

            PresenceUpdateEvent(
                user,
                this.user,
                guildId.value!!,
                old,
                new,
                shard,
                context?.get(),
            )
        }

    private suspend fun handle(
        event: InviteCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): InviteCreateEvent = with(event) {
        val data = InviteCreateData.from(invite)

        invite.inviter.value?.let { kord.cache.put(UserData.from(it)) }
        invite.targetUser.value?.let { kord.cache.put(UserData.from(it)) }

        InviteCreateEvent(data, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: InviteDelete,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): InviteDeleteEvent = with(event) {
        val data = InviteDeleteData.from(invite)
        InviteDeleteEvent(data, kord, shard, context?.get())
    }

    private suspend fun handle(
        event: GuildSoundboardSoundCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ) = with(event) {
        val data = SoundboardSoundData.from(event.sound)

        kord.cache.put(data)

        GuildSoundboardSoundCreateEvent(GuildSoundboardSound(data, kord), shard, context?.get(), kord)
    }

    private suspend fun handle(
        event: GuildSoundboardSoundUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ) = with(event) {
        val data = SoundboardSoundData.from(event.sound)

        val old = kord.cache.query {
            idEq(SoundboardSoundData::id, event.sound.soundId)
           // this is a guild event, so guild_id will be present
            idEq(SoundboardSoundData::guildId, event.sound.guildId.value!!)
        }.singleOrNull()

        kord.cache.put(data)

        GuildSoundboardSoundUpdateEvent(
            old?.let { GuildSoundboardSound(it, kord) },
            GuildSoundboardSound(data, kord),
            shard,
            context?.get(),
            kord
        )
    }

    private suspend fun handle(
        event: GuildSoundboardSoundsUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ) = with(event) {
        val data = event.data.soundboardSounds.map(SoundboardSoundData::from)

        val updates = data.map {
            val oldData = kord.cache.query {
                idEq(SoundboardSoundData::id, it.id)
                idEq(SoundboardSoundData::guildId, it.guildId.value!!)
            }.singleOrNull()
            val old = oldData?.let {GuildSoundboardSound(it, kord)}

            GuildSoundboardSoundsUpdateEvent.UpdatedGuildSoundboardSound(old, GuildSoundboardSound(it, kord))
        }

        kord.cache.putAll(data)


        GuildSoundboardSoundsUpdateEvent(updates, shard, context?.get(), kord)
    }

    private suspend fun handle(
        event: GuildSoundboardSoundDelete,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ) = with(event) {
        val query = kord.cache.query<SoundboardSoundData> {
            idEq(SoundboardSoundData::id, event.sound.soundId)
            idEq(SoundboardSoundData::guildId, event.sound.guildId)
        }
        val data = query.singleOrNull()
        query.remove()

        GuildSoundboardSoundDeleteEvent(
            data?.let { GuildSoundboardSound(it, kord) },
            event.sound.soundId,
            event.sound.guildId,
            shard,
            context?.get(),
            kord
        )
    }

    private suspend fun handle(
        event: StageInstanceCreate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ) = with(event) {
        val data = StageInstanceData.from(event.stageInstance)

        kord.cache.put(data)

        StageInstanceCreateEvent(StageInstance(data, kord), shard, context?.get(), kord)
    }

    private suspend fun handle(
        event: StageInstanceUpdate,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ) = with(event.stageInstance) {
        val data = StageInstanceData.from(this)

        val old = kord.cache.query<StageInstanceData> {
            idEq(StageInstanceData::id, data.id)
            idEq(StageInstanceData::guildId, data.guildId)
        }.singleOrNull()?.let { StageInstance(it, kord) }

        kord.cache.put(data)

        val new = StageInstance(data, kord)

        StageInstanceUpdateEvent(new, old, shard, context?.get(), kord)
    }

    private suspend fun handle(
        event: StageInstanceDelete,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ) = with(event.stageInstance) {
        val data = StageInstanceData.from(this)

        kord.cache.query {
            idEq(StageInstanceData::id, data.id)
            idEq(StageInstanceData::guildId, data.guildId)
        }.remove()

        val stageInstance = StageInstance(data, kord)

        StageInstanceDeleteEvent(stageInstance, shard, context?.get(), kord)
    }

    private suspend fun handle(
        event: SoundboardSounds,
        shard: Int,
        kord: Kord,
        context: LazyContext?,
    ): CoreSoundboardSounds {
        val data = event.data.soundboardSounds.map(SoundboardSoundData::from)

        kord.cache.putAll(data)

        return CoreSoundboardSounds(
            data.map { GuildSoundboardSound(it, kord) },
            event.data.guildId,
            shard,
            context?.get(),
            kord
        )
    }
}
