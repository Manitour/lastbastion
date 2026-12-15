package lbmock;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@Mod("lbmock")
public class Mock {
  public static final Map<String, ServerPlayer> PLAYERS = new LinkedHashMap<>();
  public static final List<String> LOG = new ArrayList<>();
  public Mock() { NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> {
    for (ServerPlayer p : List.copyOf(PLAYERS.values())) { ServerPlayer now = p.getServer().getPlayerList().getPlayer(p.getUUID()); if (now != null) { PLAYERS.put(name(now), now); now.doTick(); } }
  }); }
  static String name(ServerPlayer p) { return p.getGameProfile().getName(); }
  static class Conn extends Connection {
    final String who;
    Conn(String who) { super(PacketFlow.SERVERBOUND); this.who = who; }
    @Override public void send(Packet<?> packet, PacketSendListener listener, boolean flush) { record(packet); }
    @Override public void flushChannel() {}
    @Override public boolean isConnected() { return true; }
    void record(Packet<?> packet) {
      if (packet instanceof ClientboundBundlePacket b) { b.subPackets().forEach(this::record); return; }
      String s = null;
      if (packet instanceof ClientboundSystemChatPacket c) s = (c.overlay() ? "BAR " : "CHAT ") + c.content().getString();
      else if (packet instanceof ClientboundSetActionBarTextPacket c) s = "BAR " + c.text().getString();
      else if (packet instanceof ClientboundSetTitleTextPacket c) s = "TITLE " + c.text().getString();
      else if (packet instanceof ClientboundSetSubtitleTextPacket c) s = "SUB " + c.text().getString();
      else if (packet instanceof ClientboundSoundPacket c) { if (c.getSource() == net.minecraft.sounds.SoundSource.MASTER) s = "SOUND " + c.getSound().value().getLocation(); }
      else if (packet instanceof ClientboundOpenScreenPacket c) s = "SCREEN " + c.getTitle().getString();
      else if (packet instanceof ClientboundContainerClosePacket) s = "CLOSE";
      else if (packet instanceof ClientboundBossEventPacket) s = "BOSSBAR packet";
      else if (packet.type().id().getPath().contains("custom_payload")) { String t = ((net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket) packet).payload().type().id().toString(); if (t.contains("open") || t.contains("screen")) s = "PAYLOAD " + t; }
      if (s != null) LOG.add(who + ": " + s);
    }
  }
  public static ServerPlayer join(MinecraftServer server, String name, String uuid) {
    GameProfile profile = new GameProfile(UUID.fromString(uuid), name);
    CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
    ServerPlayer p = new ServerPlayer(server, server.overworld(), profile, cookie.clientInformation());
    Conn c = new Conn(name);
    new EmbeddedChannel(c);
    NetworkRegistry.configureMockConnection(c);
    server.getPlayerList().placeNewPlayer(c, p, cookie);
    PLAYERS.put(name, p);
    return p;
  }
  public static void leave(MinecraftServer server, String name) { ServerPlayer p = PLAYERS.remove(name); if (p != null) server.getPlayerList().remove(p); }
  public static ServerPlayer respawn(MinecraftServer server, String name) {
    ServerPlayer p = PLAYERS.get(name);
    p.connection.player = server.getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
    PLAYERS.put(name, p.connection.player);
    return p.connection.player;
  }
  public static String drain() { String s = String.join(" | ", LOG); LOG.clear(); return s; }
}
