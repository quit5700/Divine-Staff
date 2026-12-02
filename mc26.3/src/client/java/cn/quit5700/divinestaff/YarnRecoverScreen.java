package cn.quit5700.divinestaff;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

final class YarnRecoverScreen extends Screen {
    private final long token;private final int color;private int left,top,w,h;
    YarnRecoverScreen(long token){this(token,0);}
    YarnRecoverScreen(long token,int color){super(Component.translatable("screen.divine_staff.yarn.title"));this.token=token;this.color=color;}
    @Override protected void init(){
        w=Math.min(220,width-12);h=Math.min(108,height-12);left=(width-w)/2;top=(height-h)/2;
        int bw=(w-30)/2;
        addRenderableWidget(new StaffUiStyle.GrayButton(left+10,top+h-30,bw,20,Component.translatable("gui.yes"),b->{
            ClientPlayNetworking.send(new YarnNetworking.Action(2,token,color));onClose();},false));
        addRenderableWidget(new StaffUiStyle.GrayButton(left+20+bw,top+h-30,bw,20,Component.translatable("gui.no"),b->onClose(),false));
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta){
        StaffUiStyle.sprite(g,"settings_background",left,top,w,h);
        StaffUiStyle.label(g,font,title,left+8,top+8,w-16,20);
        StaffUiStyle.label(g,font,Component.translatable("screen.divine_staff.yarn.message"),left+10,top+30,w-20,h-66);
        super.extractRenderState(g,mouseX,mouseY,delta);
    }
}
