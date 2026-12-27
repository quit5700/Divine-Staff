package cn.quit5700.divinestaff;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

/** UTF-8 and atomic replacement; malformed saves fail closed instead of being overwritten. */
public final class YarnRouteStore {
    private YarnRouteStore() {}
    public static String encode(YarnRoute.Status status,long token,List<YarnRoute.Edge> edges) {
        JsonObject doc=new JsonObject();doc.addProperty("format",1);doc.addProperty("status",status.name());doc.addProperty("token",token);
        JsonArray list=new JsonArray();
        for(var e:edges){JsonArray a=new JsonArray();a.add(e.a().dimension());a.add(e.a().x());a.add(e.a().y());a.add(e.a().z());
            a.add(e.b().x());a.add(e.b().y());a.add(e.b().z());a.add(e.dashed());list.add(a);}
        doc.add("edges",list);return doc.toString();
    }
    public static YarnRoute load(Path file) throws IOException {
        YarnRoute route=new YarnRoute();if(!Files.exists(file))return route;
        if(Files.size(file)>32_000_000)throw new IOException("Route save too large");
        try {
            JsonObject doc=JsonParser.parseString(Files.readString(file,StandardCharsets.UTF_8)).getAsJsonObject();
            if(doc.get("format").getAsInt()!=1)throw new IOException("Unknown route format");
            var list=new ArrayList<YarnRoute.Edge>();
            for(var entry:doc.getAsJsonArray("edges")) {
                var a=entry.getAsJsonArray();String dim=a.get(0).getAsString();
                list.add(new YarnRoute.Edge(new YarnRoute.Point(dim,a.get(1).getAsDouble(),a.get(2).getAsDouble(),a.get(3).getAsDouble()),
                    new YarnRoute.Point(dim,a.get(4).getAsDouble(),a.get(5).getAsDouble(),a.get(6).getAsDouble()),a.get(7).getAsBoolean()));
            }
            route.restore(YarnRoute.Status.valueOf(doc.get("status").getAsString()),doc.get("token").getAsLong(),list);return route;
        } catch(RuntimeException ex){throw new IOException("Invalid route save: "+file,ex);}
    }
    public static void save(Path file,String data) throws IOException {
        Files.createDirectories(file.getParent());Path temp=file.resolveSibling(file.getFileName()+".tmp");
        Files.writeString(temp,data,StandardCharsets.UTF_8);
        try{Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
        catch(AtomicMoveNotSupportedException ex){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
    }
}
