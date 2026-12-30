package com.cynthistuff.crafting;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.util.Messages;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Crafteos de los libros de Proteccion V y Filo VI (solo en mesa de trabajo). */
public final class SpecialRecipes implements Listener {

    /**
     * Una receta: el centro siempre es un libro con un unico encantamiento.
     * grid son las 9 casillas (la central queda como ENCHANTED_BOOK).
     */
    public record Special(NamespacedKey key, String name, Material[] grid, Enchantment enchantment,
                          int inputLevel, int outputLevel, String requirement) {

        public ItemStack ingredient() {
            return book(enchantment, inputLevel);
        }

        public ItemStack result() {
            ItemStack item = book(enchantment, outputLevel);
            item.editMeta(meta -> meta.displayName(Messages.item("&b" + name)));
            return item;
        }

        private static ItemStack book(Enchantment enchantment, int level) {
            ItemStack item = new ItemStack(Material.ENCHANTED_BOOK);
            item.editMeta(EnchantmentStorageMeta.class,
                    meta -> meta.addStoredEnchant(enchantment, level, true));
            return item;
        }

        private boolean accepts(ItemStack item) {
            return item != null && item.getItemMeta() instanceof EnchantmentStorageMeta meta
                    && meta.getStoredEnchants().equals(Map.of(enchantment, inputLevel));
        }
    }

    private final CynthiStuff plugin;
    private final List<Special> recipes = new ArrayList<>();

    public SpecialRecipes(CynthiStuff plugin) {
        this.plugin = plugin;
        Material diamondBlock = Material.DIAMOND_BLOCK;
        Material ingot = Material.NETHERITE_INGOT;
        Material apple = Material.ENCHANTED_GOLDEN_APPLE;
        Material echo = Material.ECHO_SHARD;
        Material book = Material.ENCHANTED_BOOK;

        recipes.add(new Special(new NamespacedKey(plugin, "proteccion_v"), "Libro de Protección V",
                new Material[] {
                        diamondBlock, ingot, diamondBlock,
                        apple, book, apple,
                        diamondBlock, ingot, diamondBlock},
                Enchantment.PROTECTION, 4, 5, "Centro: libro con solo Protección IV"));
        recipes.add(new Special(new NamespacedKey(plugin, "filo_vi"), "Libro de Filo VI",
                new Material[] {
                        echo, ingot, echo,
                        Material.NETHER_STAR, book, diamondBlock,
                        echo, ingot, echo},
                Enchantment.SHARPNESS, 5, 6, "Centro: libro con solo Filo V"));
    }

    /** Registra las recetas (o las quita si la funcion esta desactivada). */
    public void register() {
        unregister();
        if (!plugin.featureEnabled("crafteos")) {
            return;
        }
        for (Special special : recipes) {
            ShapedRecipe recipe = new ShapedRecipe(special.key(), special.result());
            recipe.shape("abc", "def", "ghi");
            for (int i = 0; i < 9; i++) {
                // El libro se comprueba por tipo aqui y por encantamiento al preparar.
                recipe.setIngredient((char) ('a' + i), new RecipeChoice.MaterialChoice(special.grid()[i]));
            }
            plugin.getServer().addRecipe(recipe);
        }
    }

    public void unregister() {
        recipes.forEach(special -> plugin.getServer().removeRecipe(special.key()));
    }

    public List<Special> recipes() {
        return recipes;
    }

    private Special find(Recipe recipe) {
        if (recipe instanceof Keyed keyed) {
            for (Special special : recipes) {
                if (special.key().equals(keyed.getKey())) {
                    return special;
                }
            }
        }
        return null;
    }

    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        Special special = find(event.getRecipe());
        if (special == null) {
            return;
        }
        ItemStack[] matrix = event.getInventory().getMatrix();
        if (matrix.length != 9 || !special.accepts(matrix[4])) {
            event.getInventory().setResult(null);
        }
    }

    /** El fabricador automatico no pasa por la comprobacion del libro: se bloquea. */
    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (find(event.getRecipe()) != null) {
            event.setCancelled(true);
        }
    }
}
