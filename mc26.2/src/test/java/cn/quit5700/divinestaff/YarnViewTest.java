package cn.quit5700.divinestaff;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class YarnViewTest {
    private final UUID one=UUID.randomUUID(),two=UUID.randomUUID();
    private YarnRoute.Edge edge(double x,double end,double z){return new YarnRoute.Edge(new YarnRoute.Point("minecraft:overworld",x,65,z),new YarnRoute.Point("minecraft:overworld",end,65,z),false);}
    private List<YarnView.Piece> pieces(YarnView view){return view.sections().values().stream().flatMap(m->m.values().stream()).toList();}
    private Set<Integer> visible(YarnView view,long tick){var result=new HashSet<Integer>();for(var p:pieces(view))if(view.visible(p,tick))result.add(p.color());return result;}
    @Test void everyColorGetsExactlyFortyTicksAndDuplicatesDoNotAddTime(){
        var view=new YarnView();
        for(int color=0;color<7;color++)view.apply(one,color,false,List.of(edge(.25,.75,.25)));
        view.apply(two,0,false,List.of(edge(.25,.75,.25)));
        for(int tick=0;tick<560;tick++)assertEquals(Set.of((tick/40)%7),visible(view,tick));
    }
    @Test void differentDirectionsInSameCellRotateEvenWithoutIdenticalEdges(){
        var view=new YarnView();view.apply(one,0,false,List.of(edge(.1,.9,.1)));
        view.apply(two,5,false,List.of(edge(.2,.8,.8)));
        assertEquals(Set.of(0),visible(view,39));assertEquals(Set.of(5),visible(view,40));
    }
    @Test void recoveryRemovesOnlyTheOwnerAndSelectedColor(){
        var view=new YarnView();var e=edge(.25,.75,.25);
        view.apply(one,0,false,List.of(e));view.apply(two,0,false,List.of(e));view.apply(one,5,false,List.of(e));
        view.apply(one,0,true,List.of());assertEquals(2,pieces(view).size());
        view.apply(two,0,true,List.of());assertEquals(Set.of(5),visible(view,0));
        view.apply(one,5,true,List.of());assertTrue(view.sections().isEmpty());
    }
    @Test void onlyTheOverlappedCellCyclesAndNegativeBoundariesAreSplit(){
        var view=new YarnView();view.apply(one,0,false,List.of(edge(-.75,1.75,.25)));
        view.apply(two,5,false,List.of(edge(.1,.9,.5)));
        for(var piece:pieces(view)){
            if(piece.cell().x()!=0)assertTrue(view.visible(piece,40));
            else assertEquals(piece.color()==5,view.visible(piece,40));
            assertTrue(Math.abs(piece.a().x()-piece.b().x())<=1.0);
        }
    }
    @Test void solidUpgradeDoesNotLeaveGhostColorsOrDuplicateSegments(){
        var view=new YarnView();var e=edge(.25,.75,.25);
        view.apply(one,0,false,List.of(new YarnRoute.Edge(e.a(),e.b(),true)));
        view.apply(one,0,false,List.of(e));assertEquals(1,pieces(view).size());assertFalse(pieces(view).get(0).dashed());
        view.apply(one,0,true,List.of());assertTrue(view.sections().isEmpty());
    }
    @Test void dimensionsAndVerticalBlocksDoNotShareAnOverlapCycle(){
        var view=new YarnView();view.apply(one,0,false,List.of(edge(.25,.75,.25)));
        var e=new YarnRoute.Edge(new YarnRoute.Point("minecraft:the_nether",.25,65,.25),new YarnRoute.Point("minecraft:the_nether",.75,65,.25),false);
        view.apply(two,5,false,List.of(e));assertEquals(Set.of(0,5),visible(view,0));
    }
}
