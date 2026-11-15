package cn.quit5700.divinestaff;

import java.util.*;

/** Independent per-player route; no world blocks or entities are created. */
public final class YarnRoute {
    public static final int LIMIT = 100_000;
    public enum Status { READY, RECORDING, STOPPED }
    public record Point(String dimension, double x, double y, double z) {
        public Point {
            if (dimension == null || dimension.length() > 128 || !Double.isFinite(x) || !Double.isFinite(y)
                    || !Double.isFinite(z) || Math.abs(x) > 30_000_001 || Math.abs(z) > 30_000_001 || Math.abs(y)>100_000)
                throw new IllegalArgumentException("Invalid route point");
        }
        public static Point snap(String dimension, double x, double y, double z) {
            return new Point(dimension, Math.floor(x*2)/2+.25, Math.round(y*16)/16.0, Math.floor(z*2)/2+.25);
        }
        public double distance2(Point p) { return (x-p.x)*(x-p.x)+(y-p.y)*(y-p.y)+(z-p.z)*(z-p.z); }
    }
    public record Edge(Point a, Point b, boolean dashed) {}
    private record Key(Point a, Point b) {}
    private final LinkedHashMap<Key, Edge> edges = new LinkedHashMap<>();
    private Status status = Status.READY;
    private Point previous;
    private boolean previousDashed;
    private long token = new Random().nextLong();
    private Key key(Point a, Point b) {
        int c=Double.compare(a.x,b.x); if(c==0)c=Double.compare(a.y,b.y);if(c==0)c=Double.compare(a.z,b.z);
        return c<=0 ? new Key(a,b) : new Key(b,a);
    }
    public Status status() { return status; }
    public long token() { return token; }
    public int size() { return edges.size(); }
    public List<Edge> snapshot() { return List.copyOf(edges.values()); }
    public boolean start(Point p) {
        if(status!=Status.READY)return false;
        status=Status.RECORDING;previous=p;previousDashed=false;return true;
    }
    public boolean stop() {
        if(status!=Status.RECORDING)return false;
        status=Status.STOPPED;previous=null;return true;
    }
    public void suspend() { previous=null; }
    public boolean recover(long expected) {
        if(expected!=token)return false;
        edges.clear();status=Status.READY;previous=null;token++;return true;
    }
    /** Returns only new or upgraded edges, so network traffic is incremental. */
    public Edge visit(Point p, boolean dashed) {
        if(status!=Status.RECORDING)return null;
        Point a=previous;boolean air=previousDashed||dashed;previous=p;previousDashed=dashed;
        if(a==null || !a.dimension.equals(p.dimension) || a.distance2(p)>64 || a.equals(p))return null;
        if (Math.abs(p.y-a.y)>.75 && Math.abs(p.x-a.x)<.3 && Math.abs(p.z-a.z)<.3) air=true;
        Key k=key(a,p);Edge old=edges.get(k);
        if(old!=null && (!old.dashed || air))return null;
        if(old==null && edges.size()>=LIMIT){stop();return null;}
        Edge edge=new Edge(k.a,k.b,air);edges.put(k,edge);return edge;
    }
    public void restore(Status saved,long id,List<Edge> savedEdges) {
        if(savedEdges.size()>LIMIT)throw new IllegalArgumentException("Route limit");
        edges.clear();
        for(Edge e:savedEdges) {
            if(!e.a.dimension.equals(e.b.dimension)||e.a.distance2(e.b)>64)throw new IllegalArgumentException("Invalid edge");
            edges.put(key(e.a,e.b),e);
        }
        status=saved;token=id;previous=null;
    }
}
