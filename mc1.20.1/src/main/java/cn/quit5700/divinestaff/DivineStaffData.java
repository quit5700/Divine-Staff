package cn.quit5700.divinestaff;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
public final class DivineStaffData {
 public static final int MAX_MODES=32; private static final String ROOT="DivineStaff",MODES="Modes",SELECTED="Selected"; private DivineStaffData(){}
 public static List<ItemStack> modes(ItemStack staff){ CompoundTag r=root(staff); ListTag l=r.getList(MODES,Tag.TAG_COMPOUND); ArrayList<ItemStack> out=new ArrayList<>(); for(int i=0;i<l.size()&&i<MAX_MODES;i++) out.add(ItemStack.of(l.getCompound(i).getCompound("Stack"))); if(out.isEmpty())out.add(ItemStack.EMPTY); return out; }
 public static int selected(ItemStack s){return Math.max(0,Math.min(root(s).getInt(SELECTED),modes(s).size()-1));}
 public static ItemStack selectedTemplate(ItemStack s){return modes(s).get(selected(s));}
 public static void select(ItemStack s,int i){write(s,modes(s),Math.max(0,Math.min(i,modes(s).size()-1)));}
 public static void cycle(ItemStack s){List<ItemStack> m=modes(s);write(s,m,(selected(s)+1)%m.size());}
 public static boolean addMode(ItemStack s){List<ItemStack>m=modes(s);if(m.size()>=MAX_MODES)return false;m.add(ItemStack.EMPTY);write(s,m,selected(s));return true;}
 public static boolean lockTemplate(ItemStack s,int i,ItemStack t){List<ItemStack>m=modes(s);if(i<0||i>=m.size()||!m.get(i).isEmpty()||t.isEmpty())return false;m.set(i,t.copyWithCount(1));write(s,m,selected(s));return true;}
 private static CompoundTag root(ItemStack s){return s.getOrCreateTag().getCompound(ROOT);}
 private static void write(ItemStack s,List<ItemStack>m,int selected){CompoundTag r=new CompoundTag();ListTag l=new ListTag();for(ItemStack x:m){CompoundTag e=new CompoundTag();if(!x.isEmpty())e.put("Stack",x.copyWithCount(1).save(new CompoundTag()));l.add(e);}r.put(MODES,l);r.putInt(SELECTED,Math.max(0,Math.min(selected,m.size()-1)));s.getOrCreateTag().put(ROOT,r);}
}
