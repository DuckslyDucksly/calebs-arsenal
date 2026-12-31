package com.bloodmc.network;

import com.bloodmc.BloodMC;
import com.bloodmc.weapon.BloodWeaponItem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class BloodNetworking {
	private BloodNetworking() {}

	public record WeaponFirePayload(boolean isAlt) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<WeaponFirePayload> TYPE =
				new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "weapon_fire"));

		public static final StreamCodec<RegistryFriendlyByteBuf, WeaponFirePayload> CODEC =
				StreamCodec.composite(
						ByteBufCodecs.BOOL, WeaponFirePayload::isAlt,
						WeaponFirePayload::new
				);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record WeaponAnimPayload(String qavName, float recoil, String nextQav) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<WeaponAnimPayload> TYPE =
				new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "weapon_anim"));

		public static final StreamCodec<RegistryFriendlyByteBuf, WeaponAnimPayload> CODEC =
				StreamCodec.composite(
						ByteBufCodecs.STRING_UTF8, WeaponAnimPayload::qavName,
						ByteBufCodecs.FLOAT, WeaponAnimPayload::recoil,
						ByteBufCodecs.STRING_UTF8, WeaponAnimPayload::nextQav,
						WeaponAnimPayload::new
				);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record AkimboSyncPayload(int remainingTicks) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<AkimboSyncPayload> TYPE =
				new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "akimbo_sync"));

		public static final StreamCodec<RegistryFriendlyByteBuf, AkimboSyncPayload> CODEC =
				StreamCodec.composite(
						ByteBufCodecs.VAR_INT, AkimboSyncPayload::remainingTicks,
						AkimboSyncPayload::new
				);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record KillVoicelinePayload() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<KillVoicelinePayload> TYPE =
				new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "kill_voiceline"));

		public static final StreamCodec<RegistryFriendlyByteBuf, KillVoicelinePayload> CODEC =
				StreamCodec.unit(new KillVoicelinePayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public record PlayerWeaponActionPayload(int entityId, String weaponId, boolean isAlt, boolean akimbo, float recoil)
			implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<PlayerWeaponActionPayload> TYPE =
				new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(BloodMC.MOD_ID, "player_weapon_action"));

		public static final StreamCodec<RegistryFriendlyByteBuf, PlayerWeaponActionPayload> CODEC =
				StreamCodec.composite(
						ByteBufCodecs.VAR_INT, PlayerWeaponActionPayload::entityId,
						ByteBufCodecs.STRING_UTF8, PlayerWeaponActionPayload::weaponId,
						ByteBufCodecs.BOOL, PlayerWeaponActionPayload::isAlt,
						ByteBufCodecs.BOOL, PlayerWeaponActionPayload::akimbo,
						ByteBufCodecs.FLOAT, PlayerWeaponActionPayload::recoil,
						PlayerWeaponActionPayload::new
				);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void registerPayloads() {
		PayloadTypeRegistry.serverboundPlay().register(WeaponFirePayload.TYPE, WeaponFirePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WeaponAnimPayload.TYPE, WeaponAnimPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(AkimboSyncPayload.TYPE, AkimboSyncPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(KillVoicelinePayload.TYPE, KillVoicelinePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlayerWeaponActionPayload.TYPE, PlayerWeaponActionPayload.CODEC);
	}

	public static void registerServerReceivers() {
		ServerPlayNetworking.registerGlobalReceiver(WeaponFirePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> {
				if (player.isDeadOrDying() || player.isSpectator()) {
					return;
				}
				ItemStack stack = player.getMainHandItem();
				if (stack.getItem() instanceof BloodWeaponItem weapon && player.level() instanceof ServerLevel serverLevel) {
					weapon.tryFire(serverLevel, player, stack, payload.isAlt());
				}
			});
		});
	}

	public static void sendAnim(ServerPlayer player, String qavName, float recoil) {
		sendAnim(player, qavName, recoil, "");
	}

	public static void sendAnim(ServerPlayer player, String qavName, float recoil, String nextQav) {
		if (ServerPlayNetworking.canSend(player, WeaponAnimPayload.TYPE)) {
			ServerPlayNetworking.send(player, new WeaponAnimPayload(qavName, recoil, nextQav == null ? "" : nextQav));
		}
	}

	public static void sendAkimboSync(ServerPlayer player, int remainingTicks) {
		if (ServerPlayNetworking.canSend(player, AkimboSyncPayload.TYPE)) {
			ServerPlayNetworking.send(player, new AkimboSyncPayload(Math.max(0, remainingTicks)));
		}
	}

	public static void sendKillVoiceline(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, KillVoicelinePayload.TYPE)) {
			ServerPlayNetworking.send(player, new KillVoicelinePayload());
		}
	}

	public static void broadcastWeaponAction(
			ServerLevel level,
			ServerPlayer shooter,
			String weaponId,
			boolean isAlt,
			boolean akimbo,
			float recoil
	) {
		PlayerWeaponActionPayload payload = new PlayerWeaponActionPayload(
				shooter.getId(), weaponId, isAlt, akimbo, recoil
		);
		for (ServerPlayer target : level.players()) {
			if (target.distanceToSqr(shooter) <= 64.0 * 64.0 && ServerPlayNetworking.canSend(target, PlayerWeaponActionPayload.TYPE)) {
				ServerPlayNetworking.send(target, payload);
			}
		}
	}
}
