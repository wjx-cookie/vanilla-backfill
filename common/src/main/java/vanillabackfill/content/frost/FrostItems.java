package vanillabackfill.content.frost;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;

/** Card music_disc_flurry (冰封雪原).
 *
 *  26.4 Items.java:2564-2566:
 *      MUSIC_DISC_FLURRY = registerItem(ItemIds.MUSIC_DISC_FLURRY,
 *          new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
 *              .jukeboxPlayable(JukeboxSongs.FLURRY));
 *  The 26.4 items/ definition is a plain "minecraft:model" pointing at
 *  minecraft:item/music_disc_flurry, whose parent is
 *  template_music_disc with the flurry texture; both are injected verbatim
 *  by the asset channel (1.21.1 reads models/item/). Bounce uses
 *  the identical 26.4 registration shape with JukeboxSongs.BOUNCE.
 *
 *  1.21.1 HAS the JUKEBOX_SONG datapack registry and
 *  Item.Properties.jukeboxPlayable, so the injected
 *  data/minecraft/jukebox_song/flurry.json supplies the holder with the
 *  exact 26.4 values (comparator_output 7, length_in_seconds 154.0,
 *  sound_event minecraft:music_disc.flurry). Playing, stopping,
 *  comparator output and duration are all consumed by 1.21.1's native
 *  jukebox chain; no behaviour layer is reimplemented. */
public final class FrostItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private FrostItems() {}

    /** 26.4 JukeboxSongs.FLURRY / BOUNCE and their
     *  data/minecraft/jukebox_song/*.json holders, both on 1.21.1's
     *  native Registries.JUKEBOX_SONG datapack registry. */
    public static final ResourceKey<JukeboxSong> FLURRY = key("flurry");
    public static final ResourceKey<JukeboxSong> BOUNCE = key("bounce");

    private static ResourceKey<JukeboxSong> key(String path) {
        return ResourceKey.create(Registries.JUKEBOX_SONG,
                vanillabackfill.content.Frost.vanilla(path));
    }

    public static synchronized void register() {
        if (registered) return;
        for (String id : FrostIds.itemIds()) {
            Item.Properties props;
            if (id.equals("ice_ball")) {
                // 26.4 Items.java: ICE_BALL = registerItem(ItemIds.ICE_BALL,
                // IceBallItem::new, new Item.Properties().stacksTo(16)...)
                ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                        vanillabackfill.content.Frost.vanilla(id),
                        new IceBallItem(new Item.Properties().stacksTo(16))));
                continue;
            }
            if (id.equals("frostbite_spawn_egg")) {
                // 26.4 spawn egg item: identity only (entity behaviour is
                // carried by FrostEntityTypes, no 1.21.1 spawn-egg component).
                ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                        vanillabackfill.content.Frost.vanilla(id),
                        new Item(new Item.Properties())));
                continue;
            }
            ResourceKey<JukeboxSong> song = id.equals("music_disc_bounce") ? BOUNCE : FLURRY;
            ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.Frost.vanilla(id),
                    new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
                            .jukeboxPlayable(song))));
        }
        registered = true;
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }
}
