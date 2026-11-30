package pl.misiek.copperpipes.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import pl.misiek.copperpipes.block.ConnectorBlock;
import pl.misiek.copperpipes.block.PipeConnections;
import pl.misiek.copperpipes.block.entity.InletBlockEntity;
import pl.misiek.copperpipes.card.CardCopyRecipe;
import pl.misiek.copperpipes.card.CardFilter;
import pl.misiek.copperpipes.card.CardPreset;
import pl.misiek.copperpipes.card.CardPresets;
import pl.misiek.copperpipes.card.SortingCard;
import pl.misiek.copperpipes.item.PipeWrenchItem;
import pl.misiek.copperpipes.command.DemoBuilder;
import pl.misiek.copperpipes.network.PipeNetworkManager;
import pl.misiek.copperpipes.network.PipeNetworks;
import pl.misiek.copperpipes.registry.ModBlocks;
import pl.misiek.copperpipes.registry.ModComponents;
import pl.misiek.copperpipes.registry.ModItems;

/**
 * Network and sorting tests. Common layout (y = 1, inside the 8x8x8 empty structure):
 * <pre>
 *   z=1:  [source barrel] [outlet] [pipe x=2..6]
 *   z=2:                          inlet A at x=3, inlet B at x=6 (both facing +z)
 *   z=3:                          barrel A at x=3, barrel B at x=6
 * </pre>
 * Inlet A is nearer to the outlet than inlet B.
 */
public class CopperPipesGameTests {
	private static final BlockPos SOURCE = new BlockPos(0, 1, 1);
	private static final BlockPos OUTLET = new BlockPos(1, 1, 1);
	private static final BlockPos INLET_A = new BlockPos(3, 1, 2);
	private static final BlockPos INLET_B = new BlockPos(6, 1, 2);
	private static final BlockPos BARREL_A = new BlockPos(3, 1, 3);
	private static final BlockPos BARREL_B = new BlockPos(6, 1, 3);

	// ---------------------------------------------------------------- network (milestone 6)

	@GameTest(maxTicks = 200)
	public void transfersItemsThroughPipes(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		helper.destroyBlock(INLET_A); // only inlet B remains
		reconnect(helper);
		fill(helper, SOURCE, new ItemStack(Items.STONE, 40));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, BARREL_B, Items.STONE) == 40, "all 40 stone should arrive in barrel B");
			helper.assertTrue(count(helper, SOURCE, Items.STONE) == 0, "source should be empty");
		});
	}

	@GameTest(maxTicks = 300)
	public void dropsItemsInTransitWhenPipeBreaks(GameTestHelper helper) {
		// Waxed oxidized pipes are slow (16 ticks per block) and never change, so items are still on the way.
		buildLayout(helper, ModBlocks.COPPER_PIPE.waxed().oxidized());
		helper.destroyBlock(INLET_A);
		reconnect(helper);
		fill(helper, SOURCE, new ItemStack(Items.DIAMOND, 16));

		helper.runAfterDelay(20, () -> {
			helper.assertTrue(PipeNetworks.get(helper.getLevel()).itemsInTransitThrough(helper.absolutePos(new BlockPos(4, 1, 1))) == 1, "one stack should be travelling through x=4");
			helper.destroyBlock(new BlockPos(4, 1, 1));
		});
		helper.runAfterDelay(25, () -> {
			helper.assertItemEntityPresent(Items.DIAMOND, new BlockPos(4, 1, 1), 2.0);
			helper.assertTrue(PipeNetworks.get(helper.getLevel()).itemsInTransitThrough(helper.absolutePos(INLET_B)) == 0, "nothing should be left in transit to inlet B");
			helper.assertTrue(count(helper, BARREL_B, Items.DIAMOND) == 0, "nothing should reach barrel B");
			helper.succeed();
		});
	}

	/**
	 * A row of barrels with connectors on top and no pipes: the connectors touch each other, so items must pass
	 * through the nearer inlets to reach the farther ones.
	 */
	@GameTest(maxTicks = 200)
	public void itemsPassThroughAdjacentConnectors(GameTestHelper helper) {
		for (int x = 1; x <= 4; x++) {
			helper.setBlock(new BlockPos(x, 1, 4), Blocks.BARREL);
			Block connector = x == 1 ? ModBlocks.OUTLET_CONNECTOR : ModBlocks.INLET_CONNECTOR;
			helper.setBlock(new BlockPos(x, 2, 4), connector.defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
		}
		reconnect(helper);
		// x=2 has no card (overflow), x=3 takes stone, x=4 takes dirt.
		setCard(helper, new BlockPos(3, 2, 4), new SortingCard(List.of("minecraft:stone"), 0, false));
		setCard(helper, new BlockPos(4, 2, 4), new SortingCard(List.of("minecraft:dirt"), 0, false));
		fill(helper, new BlockPos(1, 1, 4), new ItemStack(Items.STONE, 16), new ItemStack(Items.DIRT, 16),
				new ItemStack(Items.COBBLESTONE, 16));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, new BlockPos(3, 1, 4), Items.STONE) == 16, "stone passes the overflow inlet");
			helper.assertTrue(count(helper, new BlockPos(4, 1, 4), Items.DIRT) == 16, "dirt passes two inlets");
			helper.assertTrue(count(helper, new BlockPos(2, 1, 4), Items.COBBLESTONE) == 16, "cobblestone goes to overflow");
		});
	}

	// ---------------------------------------------------------------- sorting (milestone 7)

	@GameTest(maxTicks = 200)
	public void filteredInletGetsMatchesAndOverflowGetsTheRest(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		setCard(helper, INLET_A, new SortingCard(List.of("minecraft:stone"), 0, false));
		fill(helper, SOURCE, new ItemStack(Items.STONE, 16), new ItemStack(Items.DIRT, 16));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, BARREL_A, Items.STONE) == 16, "stone goes to the filtered inlet A");
			helper.assertTrue(count(helper, BARREL_A, Items.DIRT) == 0, "dirt must not go to inlet A");
			helper.assertTrue(count(helper, BARREL_B, Items.DIRT) == 16, "dirt goes to the overflow inlet B");
		});
	}

	@GameTest(maxTicks = 200)
	public void higherPriorityWinsOverNearer(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		setCard(helper, INLET_A, new SortingCard(List.of("#minecraft:logs"), 1, false));
		setCard(helper, INLET_B, new SortingCard(List.of("#minecraft:logs"), 5, false));
		fill(helper, SOURCE, new ItemStack(Items.OAK_LOG, 32));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, BARREL_B, Items.OAK_LOG) == 32, "priority 5 inlet B gets all logs");
			helper.assertTrue(count(helper, BARREL_A, Items.OAK_LOG) == 0, "nearer priority 1 inlet A gets none");
		});
	}

	@GameTest(maxTicks = 200)
	public void nearestWinsWithinSamePriority(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		setCard(helper, INLET_A, new SortingCard(List.of("minecraft:stone"), 3, false));
		setCard(helper, INLET_B, new SortingCard(List.of("minecraft:stone"), 3, false));
		fill(helper, SOURCE, new ItemStack(Items.STONE, 32));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, BARREL_A, Items.STONE) == 32, "nearer inlet A gets everything");
			helper.assertTrue(count(helper, BARREL_B, Items.STONE) == 0, "farther inlet B gets nothing");
		});
	}

	@GameTest(maxTicks = 200)
	public void modRuleWithExclusion(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		setCard(helper, INLET_A, new SortingCard(List.of("@minecraft", "!minecraft:dirt"), 0, false));
		fill(helper, SOURCE, new ItemStack(Items.STONE, 16), new ItemStack(Items.DIRT, 16));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, BARREL_A, Items.STONE) == 16, "stone matches @minecraft");
			helper.assertTrue(count(helper, BARREL_B, Items.DIRT) == 16, "dirt is excluded and overflows");
		});
	}

	@GameTest(maxTicks = 200)
	public void blacklistCard(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		setCard(helper, INLET_A, new SortingCard(List.of("minecraft:dirt"), 0, true));
		fill(helper, SOURCE, new ItemStack(Items.STONE, 16), new ItemStack(Items.DIRT, 16));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, BARREL_A, Items.STONE) == 16, "blacklist accepts stone");
			helper.assertTrue(count(helper, BARREL_A, Items.DIRT) == 0, "blacklist rejects dirt");
			helper.assertTrue(count(helper, BARREL_B, Items.DIRT) == 16, "dirt overflows");
		});
	}

	@GameTest(maxTicks = 200)
	public void unmatchedItemsStayWithoutOverflow(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		setCard(helper, INLET_A, new SortingCard(List.of("minecraft:stone"), 0, false));
		setCard(helper, INLET_B, new SortingCard(List.of("minecraft:cobblestone"), 0, false));
		fill(helper, SOURCE, new ItemStack(Items.STONE, 16), new ItemStack(Items.DIRT, 16));

		helper.runAfterDelay(80, () -> {
			helper.assertTrue(count(helper, BARREL_A, Items.STONE) == 16, "stone sorted");
			helper.assertTrue(count(helper, SOURCE, Items.DIRT) == 16, "dirt has nowhere to go and stays");
			helper.assertTrue(!PipeNetworks.get(helper.getLevel()).isOutletAwake(helper.absolutePos(OUTLET)), "the outlet sleeps when nothing can move");
			helper.succeed();
		});
	}

	@GameTest
	public void ruleParsingAndMatching(GameTestHelper helper) {
		CardFilter tags = CardFilter.compile(new SortingCard(List.of("#minecraft:logs", "!minecraft:birch_log"), 0, false));
		helper.assertTrue(tags.matches(Items.OAK_LOG), "#minecraft:logs matches oak log");
		helper.assertFalse(tags.matches(Items.BIRCH_LOG), "!minecraft:birch_log excludes birch log");
		helper.assertFalse(tags.matches(Items.STONE), "stone is not a log");

		CardFilter onlyExclusions = CardFilter.compile(new SortingCard(List.of("!minecraft:dirt"), 0, false));
		helper.assertTrue(onlyExclusions.matches(Items.STONE), "only exclusions: everything else matches");
		helper.assertFalse(onlyExclusions.matches(Items.DIRT), "only exclusions: dirt excluded");

		CardFilter empty = CardFilter.compile(SortingCard.EMPTY);
		helper.assertFalse(empty.matches(Items.STONE), "empty whitelist matches nothing");

		CardFilter invalid = CardFilter.compile(new SortingCard(List.of("#", "@", "!", "Not Valid!", "minecraft:stone"), 0, false));
		helper.assertTrue(invalid.matches(Items.STONE), "invalid rules are ignored, valid ones still work");
		helper.assertFalse(invalid.matches(Items.DIRT), "invalid rules match nothing");

		CardFilter.Rule tag = CardFilter.Rule.of(CardFilter.Rule.Kind.TAG, "minecraft:logs", false).orElseThrow();
		helper.assertTrue(tag.storage().equals("#minecraft:logs") && tag.exists(), "tag rule is stored with # and exists");
		CardFilter.Rule stone = CardFilter.Rule.of(CardFilter.Rule.Kind.ITEM, "stone", true).orElseThrow();
		helper.assertTrue(stone.storage().equals("!minecraft:stone"), "item names get the minecraft namespace, exclusion gets !");
		helper.assertFalse(CardFilter.Rule.of(CardFilter.Rule.Kind.ITEM, "zle", false).orElseThrow().exists(), "a well-formed but unknown item does not exist");
		helper.assertTrue(CardFilter.Rule.of(CardFilter.Rule.Kind.ITEM, "Zle", false).isEmpty(), "upper case is not a valid id");
		helper.assertTrue(CardFilter.Rule.of(CardFilter.Rule.Kind.MOD, "minecraft", false).orElseThrow().exists(), "the minecraft mod exists");
		helper.assertFalse(CardFilter.Rule.of(CardFilter.Rule.Kind.TAG, "minecraft:nope", false).orElseThrow().exists(), "unknown tag does not exist");
		helper.succeed();
	}

	/** Catches typos in preset files and tags that failed to load (a tag with one bad entry loads as nothing). */
	@GameTest
	public void everyPresetRuleExistsAndMatchesSomething(GameTestHelper helper) {
		helper.assertTrue(CardPresets.all().size() >= 30, "all bundled presets should load, got " + CardPresets.all().size());
		for (CardPreset preset : CardPresets.all()) {
			for (String raw : preset.rules()) {
				CardFilter.Rule rule = CardFilter.Rule.parse(raw).orElseThrow(() -> helper.assertionException("invalid rule " + raw));
				helper.assertTrue(rule.exists(), raw + " in preset " + preset.icon().getRegisteredName() + " should exist");
				CardFilter filter = CardFilter.compile(new SortingCard(List.of(raw), 0, false));
				helper.assertTrue(BuiltInRegistries.ITEM.stream().anyMatch(filter::matches), raw + " should match at least one item");
			}
		}
		helper.succeed();
	}

	@GameTest
	public void rawMaterialAndProductPresetsDoNotOverlap(GameTestHelper helper) {
		CardFilter raw = presetByIcon(helper, Items.COPPER_INGOT);
		CardFilter building = presetByIcon(helper, item("cut_copper"));
		CardFilter copperItems = presetByIcon(helper, item("copper_chest"));
		for (Item item : items("copper_ingot", "raw_copper", "copper_ore", "copper_block")) {
			helper.assertTrue(raw.matches(item), item + " is a copper raw material");
			helper.assertFalse(building.matches(item) || copperItems.matches(item), item + " is not a copper product");
		}
		for (Item item : items("waxed_oxidized_cut_copper_stairs", "copper_door", "exposed_copper")) {
			helper.assertTrue(building.matches(item), item + " is a copper building block");
			helper.assertFalse(raw.matches(item), item + " is not a copper raw material");
		}
		for (Item item : items("copper_chest", "weathered_copper_golem_statue", "copper_lantern")) {
			helper.assertTrue(copperItems.matches(item), item + " is a copper item");
			helper.assertFalse(raw.matches(item), item + " is not a copper raw material");
		}
		helper.assertFalse(copperItems.matches(item("copper_pickaxe")), "copper tools belong to the tools preset");
		helper.succeed();
	}

	private static Item item(String name) {
		return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(name));
	}

	private static List<Item> items(String... names) {
		return java.util.Arrays.stream(names).map(CopperPipesGameTests::item).toList();
	}

	private static CardFilter presetByIcon(GameTestHelper helper, Item icon) {
		CardPreset preset = CardPresets.all().stream().filter(p -> p.icon().value() == icon).findFirst()
				.orElseThrow(() -> helper.assertionException("no preset with icon " + icon));
		return CardFilter.compile(new SortingCard(preset.rules(), 0, false));
	}

	@GameTest
	public void goldPresetSortsGoldButNotGoldTools(GameTestHelper helper) {
		CardPreset gold = CardPresets.all().stream()
				.filter(preset -> preset.icon().value() == Items.GOLD_INGOT)
				.findFirst().orElseThrow(() -> helper.assertionException("the gold preset should be loaded"));
		SortingCard card = new SortingCard(gold.rules(), 0, false);
		CardFilter filter = CardFilter.compile(card);
		for (Item item : List.of(Items.GOLD_INGOT, Items.GOLD_NUGGET, Items.GOLD_BLOCK, Items.RAW_GOLD, Items.GOLD_ORE)) {
			helper.assertTrue(filter.matches(item), item + " should pass the gold preset");
		}
		for (Item item : List.of(Items.GOLDEN_PICKAXE, Items.GOLDEN_SWORD, Items.GOLDEN_HELMET, Items.IRON_INGOT)) {
			helper.assertFalse(filter.matches(item), item + " should not pass the gold preset");
		}
		helper.succeed();
	}

	@GameTest
	public void explainAgreesWithMatches(GameTestHelper helper) {
		List<SortingCard> cards = List.of(
				new SortingCard(List.of("#minecraft:logs", "!minecraft:birch_log"), 0, false),
				new SortingCard(List.of("#minecraft:logs", "!minecraft:birch_log"), 0, true),
				new SortingCard(List.of("!minecraft:dirt"), 0, false),
				SortingCard.EMPTY);
		List<Item> items = List.of(Items.OAK_LOG, Items.BIRCH_LOG, Items.DIRT, Items.STONE);
		for (SortingCard card : cards) {
			CardFilter filter = CardFilter.compile(card);
			for (Item item : items) {
				helper.assertTrue(CardFilter.explain(card, item).passes() == filter.matches(item), "explain and matches disagree on " + item + " for " + card);
			}
		}
		CardFilter.Verdict birch = CardFilter.explain(cards.get(0), Items.BIRCH_LOG);
		helper.assertTrue(birch.rule() != null && birch.rule().negated(), "birch log should be decided by the exclusion");
		CardFilter.Verdict oak = CardFilter.explain(cards.get(0), Items.OAK_LOG);
		helper.assertTrue(oak.rule() != null && oak.rule().value().equals("minecraft:logs"), "oak log should be decided by the logs tag");
		helper.assertTrue(CardFilter.explain(cards.get(0), Items.STONE).rule() == null, "no rule decides stone");
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void wrenchDisconnectsASide(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		BlockPos pipeNextToA = helper.absolutePos(new BlockPos(3, 1, 1));
		helper.assertTrue(PipeWrenchItem.toggleSide(helper.getLevel(), pipeNextToA, Direction.SOUTH), "first toggle disables");
		helper.assertFalse(PipeConnections.isConnected(helper.getLevel().getBlockState(helper.absolutePos(INLET_A)), Direction.NORTH),
				"inlet A drops its link to the disabled pipe side");
		fill(helper, SOURCE, new ItemStack(Items.STONE, 32));

		helper.succeedWhen(() -> {
			helper.assertTrue(count(helper, BARREL_B, Items.STONE) == 32, "everything goes to inlet B");
			helper.assertTrue(count(helper, BARREL_A, Items.STONE) == 0, "inlet A is cut off");
		});
	}

	@GameTest
	public void wrenchReconnectsASide(GameTestHelper helper) {
		buildLayout(helper, ModBlocks.COPPER_PIPE.weathering().unaffected());
		BlockPos pipe = helper.absolutePos(new BlockPos(3, 1, 1));
		PipeWrenchItem.toggleSide(helper.getLevel(), pipe, Direction.SOUTH);
		helper.assertFalse(PipeWrenchItem.toggleSide(helper.getLevel(), pipe, Direction.SOUTH), "second toggle enables");
		helper.assertTrue(PipeConnections.isConnected(helper.getLevel().getBlockState(pipe), Direction.SOUTH), "pipe links to inlet A again");
		helper.assertTrue(PipeConnections.isConnected(helper.getLevel().getBlockState(helper.absolutePos(INLET_A)), Direction.NORTH),
				"inlet A links back");
		helper.succeed();
	}

	/** The demo's return pipes carry sorted items back to the input, so something must travel through them. */
	@GameTest(maxTicks = 600, padding = 32)
	public void demoItemsCirculate(GameTestHelper helper) {
		BlockPos origin = helper.absolutePos(new BlockPos(0, 1, 0));
		DemoBuilder.buildAt(helper.getLevel(), origin);
		helper.succeedWhen(() -> {
			PipeNetworkManager manager = PipeNetworks.get(helper.getLevel());
			int returning = manager.itemsInTransitThrough(origin.offset(0, 0, -3)) + manager.itemsInTransitThrough(origin.offset(0, 0, 3));
			helper.assertTrue(returning > 0, "items should flow back to the input through the return pipes");
		});
	}

	// ---------------------------------------------------------------- card copy (milestone 8)

	@GameTest
	public void cardCopyRecipe(GameTestHelper helper) {
		ItemStack card = new ItemStack(ModItems.SORTING_CARD);
		SortingCard data = new SortingCard(List.of("#minecraft:logs", "!minecraft:birch_log"), 7, true);
		card.set(ModComponents.SORTING_CARD, data);
		ItemStack paper = new ItemStack(Items.PAPER);

		CraftingInput ok = CraftingInput.of(2, 1, List.of(card, paper));
		helper.assertTrue(CardCopyRecipe.INSTANCE.matches(ok, helper.getLevel()), "card + paper matches");
		ItemStack result = CardCopyRecipe.INSTANCE.assemble(ok);
		helper.assertTrue(result.getCount() == 2, "two cards come out");
		helper.assertTrue(data.equals(result.get(ModComponents.SORTING_CARD)), "copies keep rules, priority and mode");

		helper.assertFalse(CardCopyRecipe.INSTANCE.matches(CraftingInput.of(1, 1, List.of(card)), helper.getLevel()), "card alone does not match");
		helper.assertFalse(CardCopyRecipe.INSTANCE.matches(CraftingInput.of(3, 1, List.of(card, paper, paper)), helper.getLevel()), "two papers do not match");
		helper.assertFalse(CardCopyRecipe.INSTANCE.matches(CraftingInput.of(3, 1, List.of(card, card.copy(), paper)), helper.getLevel()), "two cards do not match");
		helper.succeed();
	}

	// ---------------------------------------------------------------- helpers

	private static void buildLayout(GameTestHelper helper, Block pipe) {
		helper.setBlock(SOURCE, Blocks.BARREL);
		helper.setBlock(BARREL_A, Blocks.BARREL);
		helper.setBlock(BARREL_B, Blocks.BARREL);
		helper.setBlock(OUTLET, ModBlocks.OUTLET_CONNECTOR.defaultBlockState().setValue(ConnectorBlock.FACING, Direction.WEST));
		for (int x = 2; x <= 6; x++) {
			helper.setBlock(new BlockPos(x, 1, 1), pipe);
		}
		helper.setBlock(INLET_A, ModBlocks.INLET_CONNECTOR.defaultBlockState().setValue(ConnectorBlock.FACING, Direction.SOUTH));
		helper.setBlock(INLET_B, ModBlocks.INLET_CONNECTOR.defaultBlockState().setValue(ConnectorBlock.FACING, Direction.SOUTH));
		reconnect(helper);
	}

	/** setBlock skips placement logic, so compute the connection properties like a player placement would. */
	private static void reconnect(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int y = 1; y <= 2; y++) {
			for (int x = 0; x < 8; x++) {
				for (int z = 0; z < 8; z++) {
					BlockPos pos = helper.absolutePos(new BlockPos(x, y, z));
					var state = level.getBlockState(pos);
					if (state.hasProperty(PipeConnections.PROPERTY_BY_DIRECTION.get(Direction.NORTH))) {
						level.setBlock(pos, PipeConnections.withConnections(level, pos, state), Block.UPDATE_ALL);
					}
				}
			}
		}
	}

	private static void setCard(GameTestHelper helper, BlockPos inlet, SortingCard card) {
		ItemStack stack = new ItemStack(ModItems.SORTING_CARD);
		stack.set(ModComponents.SORTING_CARD, card);
		helper.getBlockEntity(inlet, InletBlockEntity.class).setCard(stack);
	}

	private static void fill(GameTestHelper helper, BlockPos barrel, ItemStack... stacks) {
		BarrelBlockEntity container = helper.getBlockEntity(barrel, BarrelBlockEntity.class);
		for (int i = 0; i < stacks.length; i++) {
			container.setItem(i, stacks[i]);
		}
		container.setChanged();
	}

	private static int count(GameTestHelper helper, BlockPos barrel, Item item) {
		BarrelBlockEntity container = helper.getBlockEntity(barrel, BarrelBlockEntity.class);
		int total = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (stack.is(item)) {
				total += stack.getCount();
			}
		}
		return total;
	}
}
