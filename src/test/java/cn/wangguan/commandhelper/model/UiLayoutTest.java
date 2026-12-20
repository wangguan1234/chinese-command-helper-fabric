package cn.wangguan.commandhelper.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UiLayoutTest {
    @Test void commonAndCompactGuiSizesKeepControlsInsideTheScreen(){
        for(int[] size:new int[][]{{320,240},{426,240},{640,360},{683,384},{960,540},{1280,720}}){
            var layout=UiLayout.of(size[0],size[1]);
            assertTrue(layout.x()>=0);assertTrue(layout.x()+layout.width()<=size[0]);assertTrue(layout.width()-180>0);
            assertTrue(92+(layout.rows()-1)*32+29<layout.footerY()-13);
            assertTrue(69+(layout.formRows()-1)*48+44<layout.footerY()-36);
            assertTrue(layout.footerY()+20<=size[1]);
        }
    }
    @Test void removingLastFavoriteOnLastPageClampsToAnExistingPage(){
        assertEquals(0,UiLayout.clampPage(1,3,3));assertEquals(0,UiLayout.clampPage(9,0,3));
        assertEquals(1,UiLayout.clampPage(8,4,3));assertEquals(0,UiLayout.clampPage(-1,100,3));
    }
}
