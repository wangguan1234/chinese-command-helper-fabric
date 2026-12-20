package cn.wangguan.commandhelper.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BlockSearchTest {
    @Test void chinesePinyinAndEnglishIdFindTheSameBlock(){
        String label="深层钻石矿石", id="minecraft:deepslate_diamond_ore", pinyin=BlockSearch.pinyin(label);
        assertTrue(BlockSearch.matches(label,id,pinyin,"钻石"));
        assertTrue(BlockSearch.matches(label,id,pinyin,"zuanshi"));
        assertTrue(BlockSearch.matches(label,id,pinyin,"shen ceng zuan shi"));
        assertTrue(BlockSearch.matches(label,id,pinyin,"diamond_ore"));
        assertTrue(BlockSearch.matches(label,id,pinyin,"MINECRAFT:DEEPSLATE"));
        assertFalse(BlockSearch.matches(label,id,pinyin,"yuan gu"));
    }
    @Test void debrisAndTreesAreSearchableByPinyin(){
        assertTrue(BlockSearch.matches("远古残骸","minecraft:ancient_debris",BlockSearch.pinyin("远古残骸"),"yuangucanhai"));
        assertTrue(BlockSearch.matches("橡木原木","minecraft:oak_log",BlockSearch.pinyin("橡木原木"),"xiangmuyuanmu"));
    }
    @Test void hintsDistinguishNaturalAndCraftedBlocks(){
        assertTrue(BlockSearch.hint("minecraft:diamond_ore").contains("天然"));
        assertTrue(BlockSearch.hint("minecraft:diamond_block").contains("不是"));
        assertTrue(BlockSearch.hint("minecraft:netherite_block").contains("不是"));
        assertTrue(BlockSearch.hint("minecraft:oak_log").contains("树干"));
        assertTrue(BlockSearch.hint("minecraft:oak_planks").contains("原木"));
    }
}
