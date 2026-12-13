package dev.celestiacraft.cmi.common.register;

import blusunrize.immersiveengineering.common.blocks.wooden.TreatedWoodStyles;
import blusunrize.immersiveengineering.common.register.IEBlocks;
import dev.celestiacraft.cmi.Cmi;
import dev.celestiacraft.cmi.common.register.block.MultiblockBlocks;
import dev.celestiacraft.cmi.common.register.block.OtherBlocks;
import dev.celestiacraft.cmi.common.register.block.WallBlocks;
import dev.celestiacraft.cmi.tags.CmiBlockTags;
import dev.celestiacraft.libs.compat.patchouli.multiblock.DefineBlockBuilder;
import dev.celestiacraft.libs.compat.patchouli.multiblock.PropertyImmutableMap;
import dev.celestiacraft.libs.compat.patchouli.multiblock.StructureBuilder;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.Lazy;
import slimeknights.tconstruct.shared.TinkerMaterials;
import vazkii.patchouli.api.IMultiblock;

public class CmiMultiblock {
	public static final Lazy<IMultiblock>
			WATER_PUMP,
			LAVA_PUMP,
			BLAZING_BLOOD_PUMP,
			TEST_MULTIBLOCK,
			TEST_COKE_OVEN;

	static {
		WATER_PUMP = structure(StructureBuilder.create(new String[][] {
						{
								"DED",
								"E E",
								"DED"
						},
						{
								"C C",
								"   ",
								"C C"
						},
						{
								"C C",
								"   ",
								"C C"
						},
						{
								"AAA",
								"A0A",
								"AAA"
						}
				})
				.define('A', (builder) -> {
					builder.block(IEBlocks.WoodenDecoration.TREATED_WOOD.get(TreatedWoodStyles.HORIZONTAL).get());
				})
				.define('0', (builder) -> {
					builder.block(WallBlocks.WATER_WELL.get());
				})
				.define('C', (builder) -> {
					builder.block(IEBlocks.WoodenDecoration.TREATED_FENCE.get());
				})
				.define('D', (builder) -> {
					builder.block(IEBlocks.WoodenDecoration.TREATED_SCAFFOLDING.get());
				})
				.define(' ', DefineBlockBuilder::any)
				.define('E', (builder) -> {
					builder.map(IEBlocks.TO_SLAB.get(IEBlocks.WoodenDecoration.TREATED_WOOD.get(TreatedWoodStyles.HORIZONTAL).getId()).get(), PropertyImmutableMap.create()
							.add(SlabBlock.TYPE, SlabType.TOP)
							.build());
				}));

		LAVA_PUMP = structure(StructureBuilder.create(new String[][] {
						{
								"DED",
								"E E",
								"DED"
						},
						{
								"C C",
								"   ",
								"C C"
						},
						{
								"C C",
								"   ",
								"C C"
						},
						{
								"AAA",
								"A0A",
								"AAA"
						}
				})
				.define('A', (builder) -> {
					builder.block(TinkerMaterials.nahuatl.get());
				})
				.define('0', (builder) -> {
					builder.block(WallBlocks.LAVA_WELL.get());
				})
				.define('C', (builder) -> {
					builder.block(TinkerMaterials.nahuatl.getFence());
				})
				.define('D', (builder) -> {
					builder.block(OtherBlocks.NAHUATL_SCAFFOLD.get());
				})
				.define(' ', DefineBlockBuilder::any)
				.define('E', (builder) -> {
					builder.map(TinkerMaterials.nahuatl.getSlab(), PropertyImmutableMap.create()
							.add(SlabBlock.TYPE, SlabType.TOP)
							.build());
				}));

		BLAZING_BLOOD_PUMP = structure(StructureBuilder.create(new String[][] {
						{
								"DED",
								"E E",
								"DED"
						},
						{
								"C C",
								"   ",
								"C C"
						},
						{
								"C C",
								"   ",
								"C C"
						},
						{
								"AAA",
								"A0A",
								"AAA"
						}
				})
				.define('A', (builder) -> {
					builder.block(TinkerMaterials.blazewood.get());
				})
				.define('0', (builder) -> {
					builder.block(WallBlocks.BLAZING_BLOOD_WELL.get());
				})
				.define('C', (builder) -> {
					builder.block(TinkerMaterials.blazewood.getFence());
				})
				.define('D', (builder) -> {
					builder.block(OtherBlocks.BLAZEWOOD_SCAFFOLD.get());
				})
				.define(' ', DefineBlockBuilder::any)
				.define('E', (builder) -> {
					builder.map(TinkerMaterials.blazewood.getSlab(), PropertyImmutableMap.create()
							.add(SlabBlock.TYPE, SlabType.TOP)
							.build());
				}));

		TEST_MULTIBLOCK = structure(StructureBuilder.create(new String[][] {
						{
								"AAA",
								"AAA",
								"AAA"
						},
						{
								"AAA",
								"0AA",
								"AAA"
						},
						{
								"AAA",
								"AAA",
								"AAA"
						}
				})
				// 外壳
				.define('A', (builder) -> {
					builder.tag(Tags.Blocks.COBBLESTONE);
				})
				.define('0', (builder) -> {
					builder.block(MultiblockBlocks.TEST_MULTIBLOCK.get());
				}));

		TEST_COKE_OVEN = structure(StructureBuilder.create(new String[][] {
						{
								"AAA",
								"AAA",
								"AAA"
						},
						{
								"AAA",
								"0AA",
								"AAA"
						},
						{
								"AAA",
								"AAA",
								"AAA"
						}
				})
				// 外壳
				.define('A', (builder) -> {
					builder.tag(CmiBlockTags.COKE_OVEN_STRUCTURE);
				})
				// 控制器
				.define('0', (builder) -> {
					builder.block(MultiblockBlocks.TEST_COKE_OVEN.get());
				}));
	}

	private static Lazy<IMultiblock> structure(StructureBuilder structure) {
		return Lazy.of(structure::build);
	}

	public static void register() {
		Cmi.LOGGER.info("{} Multiblocks Registered!", Cmi.NAME);
	}
}