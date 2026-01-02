package xyz.binero.mcmod.mixin;

import static xyz.binero.mcmod.AutoUpdateScoreboardNames.LOGGER;

import com.mojang.authlib.GameProfile;
import java.util.Optional;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserNameToIdResolver;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.server.players.PlayerList.class)
public abstract class PlayerList {
    @Final
    @Shadow
    private MinecraftServer server;

    @Inject(method = "placeNewPlayer", at = @At("HEAD"))
    private void bin$onPlaceNewPlayer(
            final Connection connection,
            final ServerPlayer serverPlayer,
            final CommonListenerCookie commonListenerCookie,
            final CallbackInfo ci) {
        final GameProfile profile = serverPlayer.getGameProfile();
        final UserNameToIdResolver userNameToIdResolver = this.server.services().nameToIdCache();
        final Optional<NameAndId> optional = userNameToIdResolver.get(profile.id());

        if (optional.isEmpty()) {
            return;
        }

        final NameAndId cachedNameAndId = optional.get();
        if (!cachedNameAndId.name().equals(profile.name())) {
            this.bin$updateScoreboard(cachedNameAndId, profile);
        }
    }

    @Unique
    private void bin$updateScoreboard(final NameAndId previous, final GameProfile current) {
        final Scoreboard scoreboard = this.server.getScoreboard();
        final ScoreHolder previousHolder = ScoreHolder.forNameOnly(previous.name());
        final ScoreHolder currentHolder = ScoreHolder.forNameOnly(current.name());

        final var scores = scoreboard.listPlayerScores(previousHolder);
        scores.forEach((objective, score) -> {
            scoreboard.getOrCreatePlayerScore(currentHolder, objective).set(score);
        });

        scoreboard.resetAllPlayerScores(previousHolder);

        LOGGER.info("Updated {} scoreboard entries from '{}' to '{}'", scores.size(), previous.name(), current.name());
    }
}
