package dev.polymerpatch.an;

import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import eu.pb4.polymer.core.api.block.PolymerBlock;
import eu.pb4.polymer.core.api.item.PolymerItem;
import eu.pb4.polymer.core.api.utils.PolymerSyncedObject;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.rsm.api.RegistrySyncUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Server-side Polymer patch for Advanced Netherite.
 *
 * <p>Every item, block and creative tab registered by Advanced Netherite is
 * wrapped with a Polymer overlay that maps it to an equivalent vanilla entry
 * for unmodded clients. The Advanced Netherite assets (models, textures,
 * equipment definitions) are shipped to the client through the Polymer
 * resource pack, so the client still renders the mod's own models.</p>
 */
public final class AdvancedNetheritePolymer implements ModInitializer {
    public static final String MOD_ID = "advancednetherite_polymer";
    public static final String TARGET_NAMESPACE = "advancednetherite";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PolymerResourcePackUtils.addModAssets(TARGET_NAMESPACE);
        PolymerResourcePackUtils.markAsRequired();

        ServerLifecycleEvents.SERVER_STARTED.register(AdvancedNetheritePolymer::runSelfCheck);
    }

    /**
     * Wraps every Advanced Netherite registry entry with a Polymer overlay.
     * Called from a mixin at the end of Advanced Netherite's initializer,
     * while the registries are still writable.
     */
    public static void patchAll() {
        int items = patchItems();
        int blocks = patchBlocks();
        int tabs = patchCreativeTabs();

        LOGGER.info("Polymer patch for Advanced Netherite: {} items, {} blocks, {} creative tabs", items, blocks, tabs);
    }

    /**
     * Verifies at server start that every Advanced Netherite entry has an overlay
     * mapping to vanilla content and that the matching client assets exist.
     */
    private static void runSelfCheck(MinecraftServer server) {
        ModContainer target = FabricLoader.getInstance().getModContainer(TARGET_NAMESPACE).orElse(null);
        if (target == null) {
            LOGGER.error("Self-check: mod {} is not present", TARGET_NAMESPACE);
            return;
        }

        int checked = 0;
        int errors = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(TARGET_NAMESPACE)) {
                continue;
            }
            checked++;
            if (!(PolymerSyncedObject.getSyncedObject(BuiltInRegistries.ITEM, item) instanceof PolymerItem overlay)) {
                LOGGER.error("Self-check: item {} has no polymer overlay", id);
                errors++;
                continue;
            }
            Item clientItem = overlay.getPolymerItem(item.getDefaultInstance(), null);
            if (clientItem == null || !"minecraft".equals(BuiltInRegistries.ITEM.getKey(clientItem).getNamespace())) {
                LOGGER.error("Self-check: item {} does not map to a vanilla item", id);
                errors++;
            }
            Identifier model = overlay.getPolymerItemModel(item.getDefaultInstance(), null, null);
            if (model != null && !(assetExists(target, "items/" + model.getPath() + ".json")
                    && assetExists(target, "models/item/" + model.getPath() + ".json"))) {
                LOGGER.error("Self-check: item {} has no client model {}", id, model);
                errors++;
            }
        }

        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(TARGET_NAMESPACE)) {
                continue;
            }
            checked++;
            if (!(PolymerSyncedObject.getSyncedObject(BuiltInRegistries.BLOCK, block) instanceof PolymerBlock overlay)) {
                LOGGER.error("Self-check: block {} has no polymer overlay", id);
                errors++;
                continue;
            }
            BlockState clientState = overlay.getPolymerBlockState(block.defaultBlockState(), null);
            if (!"minecraft".equals(BuiltInRegistries.BLOCK.getKey(clientState.getBlock()).getNamespace())) {
                LOGGER.error("Self-check: block {} does not map to a vanilla block state", id);
                errors++;
            }
            if (!assetExists(target, "models/block/" + id.getPath() + ".json")) {
                LOGGER.error("Self-check: block {} has no client model", id);
                errors++;
            }
        }

        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (id == null || !id.getNamespace().equals(TARGET_NAMESPACE)) {
                continue;
            }
            checked++;
            if (!RegistrySyncUtils.isServerEntry(BuiltInRegistries.CREATIVE_MODE_TAB, tab)) {
                LOGGER.error("Self-check: creative tab {} is not marked server side", id);
                errors++;
            }
        }

        LOGGER.info("Self-check finished: {} entries checked, {} errors", checked, errors);
    }

    private static boolean assetExists(ModContainer mod, String relative) {
        return mod.findPath("assets/" + TARGET_NAMESPACE + "/" + relative).isPresent();
    }

    private static int patchItems() {
        int count = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(TARGET_NAMESPACE)) {
                continue;
            }
            Item vanilla = vanillaItemFor(id.getPath());
            if (vanilla == null) {
                LOGGER.warn("No vanilla mapping for item {}, leaving it untouched", id);
                continue;
            }
            PolymerItem.registerOverlay(item, new ItemOverlay(vanilla, id));
            count++;
        }
        return count;
    }

    private static int patchBlocks() {
        int count = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(TARGET_NAMESPACE)) {
                continue;
            }
            BlockState clientState = PolymerBlockResourceUtils.requestBlock(
                    BlockModelType.FULL_BLOCK,
                    PolymerBlockModel.of(Identifier.fromNamespaceAndPath(TARGET_NAMESPACE, "block/" + id.getPath())));
            if (clientState == null) {
                LOGGER.warn("No polymer block states left, falling back to netherite block for {}", id);
                clientState = Blocks.NETHERITE_BLOCK.defaultBlockState();
            }
            PolymerBlock.registerOverlay(block, new BlockOverlay(clientState));
            count++;
        }
        return count;
    }

    private static int patchCreativeTabs() {
        int count = 0;
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (id == null || !id.getNamespace().equals(TARGET_NAMESPACE)) {
                continue;
            }
            // The tab stays server side; vanilla clients simply never see it.
            RegistrySyncUtils.setServerEntry(BuiltInRegistries.CREATIVE_MODE_TAB, tab);
            count++;
        }
        return count;
    }

    /**
     * Maps {@code netherite_<tier>_<kind>} to the matching vanilla netherite entry.
     */
    private static @Nullable Item vanillaItemFor(String path) {
        if (!path.startsWith("netherite_")) {
            return null;
        }
        int split = path.indexOf('_', "netherite_".length());
        if (split < 0) {
            return null;
        }
        String kind = path.substring(split + 1);
        return switch (kind) {
            case "ingot" -> Items.NETHERITE_INGOT;
            case "block" -> Items.NETHERITE_BLOCK;
            case "helmet" -> Items.NETHERITE_HELMET;
            case "chestplate" -> Items.NETHERITE_CHESTPLATE;
            case "leggings" -> Items.NETHERITE_LEGGINGS;
            case "boots" -> Items.NETHERITE_BOOTS;
            case "axe" -> Items.NETHERITE_AXE;
            case "hoe" -> Items.NETHERITE_HOE;
            case "pickaxe" -> Items.NETHERITE_PICKAXE;
            case "shovel" -> Items.NETHERITE_SHOVEL;
            case "sword" -> Items.NETHERITE_SWORD;
            case "spear" -> Items.NETHERITE_SPEAR;
            default -> null;
        };
    }

    private record ItemOverlay(Item vanilla, @Nullable Identifier model) implements PolymerItem {
        @Override
        public Item getPolymerItem(ItemStack stack, PacketContext context) {
            return this.vanilla;
        }

        @Override
        public @Nullable Identifier getPolymerItemModel(ItemStack stack, PacketContext context, HolderLookup.Provider lookup) {
            return this.model;
        }
    }

    private record BlockOverlay(BlockState clientState) implements PolymerTexturedBlock {
        @Override
        public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
            return this.clientState;
        }
    }
}
