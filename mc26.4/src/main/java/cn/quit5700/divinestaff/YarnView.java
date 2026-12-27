package cn.quit5700.divinestaff;

import java.util.*;

/** Client-independent geometry index. Cuts edges at block boundaries before cycling colors. */
public final class YarnView {
    public record Section(String dimension,int x,int y,int z) {}
    public record Track(UUID owner,int color) {}
    public record Cell(String dimension,int x,int y,int z) {}
    public record Piece(YarnRoute.Point a,YarnRoute.Point b,boolean dashed,int color,Track track,Cell cell) {}
    private record EdgeKey(YarnRoute.Point a,YarnRoute.Point b) {}
    private final Map<Section,Map<Piece,Piece>> sections=new HashMap<>();
    private final Map<Track,Map<EdgeKey,List<Piece>>> tracks=new HashMap<>();
    private final Map<Cell,int[]> colors=new HashMap<>();
    public Map<Section,Map<Piece,Piece>> sections(){ return sections; }
    public void clear(){sections.clear();tracks.clear();colors.clear();}
    private static Section section(Cell c){return new Section(c.dimension,Math.floorDiv(c.x,16),Math.floorDiv(c.y,16),Math.floorDiv(c.z,16));}
    private void remove(Piece piece){
        var section=section(piece.cell);var map=sections.get(section);
        if(map!=null){map.remove(piece);if(map.isEmpty())sections.remove(section);}
        var counts=colors.get(piece.cell);counts[piece.color]--;
        if(Arrays.stream(counts).sum()==0)colors.remove(piece.cell);
    }
    public void apply(UUID owner,int color,boolean reset,List<YarnRoute.Edge> edges){
        YarnColor.at(color);var track=new Track(owner,color);
        if(reset){var old=tracks.remove(track);if(old!=null)for(var pieces:old.values())for(var piece:pieces)remove(piece);}
        var map=tracks.computeIfAbsent(track,k->new HashMap<>());
        for(var edge:edges){
            var key=canonical(edge);var old=map.remove(key);
            if(old!=null)for(var piece:old)remove(piece);
            var pieces=cut(track,edge);map.put(key,pieces);
            for(var piece:pieces){
                sections.computeIfAbsent(section(piece.cell),k->new HashMap<>()).put(piece,piece);
                colors.computeIfAbsent(piece.cell,k->new int[YarnColor.values().length])[color]++;
            }
        }
    }
    private static EdgeKey canonical(YarnRoute.Edge e){
        var a=e.a();var b=e.b();int cmp=Double.compare(a.x(),b.x());
        if(cmp==0)cmp=Double.compare(a.y(),b.y());if(cmp==0)cmp=Double.compare(a.z(),b.z());
        return cmp<=0?new EdgeKey(a,b):new EdgeKey(b,a);
    }
    public boolean visible(Piece p,long gameTicks){
        int[] counts=colors.get(p.cell);if(counts==null)return false;
        int n=0;for(int count:counts)if(count>0)n++;
        int selected=(int)Math.floorMod(Math.floorDiv(gameTicks,40L),(long)n);
        for(int color=0;color<counts.length;color++)if(counts[color]>0 && selected--==0)return p.color==color;
        return false;
    }
    private static YarnRoute.Point lerp(YarnRoute.Point a,YarnRoute.Point b,double t){
        return new YarnRoute.Point(a.dimension(),a.x()+(b.x()-a.x())*t,a.y()+(b.y()-a.y())*t,a.z()+(b.z()-a.z())*t);
    }
    private static List<Piece> cut(Track track,YarnRoute.Edge edge){
        var a=edge.a();var b=edge.b();var ts=new TreeSet<Double>();ts.add(0d);ts.add(1d);
        double[] from={a.x(),a.y(),a.z()},to={b.x(),b.y(),b.z()};
        for(int axis=0;axis<3;axis++)if(from[axis]!=to[axis]){
            double low=Math.min(from[axis],to[axis]),high=Math.max(from[axis],to[axis]);
            for(double bound=Math.floor(low)+1;bound<high;bound++)ts.add((bound-from[axis])/(to[axis]-from[axis]));
        }
        var result=new ArrayList<Piece>();double previous=0;
        for(double t:ts){if(t<=previous)continue;
            var mid=lerp(a,b,(previous+t)/2);var cell=new Cell(a.dimension(),(int)Math.floor(mid.x()),(int)Math.floor(mid.y()),(int)Math.floor(mid.z()));
            result.add(new Piece(lerp(a,b,previous),lerp(a,b,t),edge.dashed(),track.color,track,cell));previous=t;
        }
        return result;
    }
}
