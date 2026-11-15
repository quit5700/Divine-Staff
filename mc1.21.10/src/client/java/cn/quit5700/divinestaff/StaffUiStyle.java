package cn.quit5700.divinestaff;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
final class StaffUiStyle {
 private StaffUiStyle(){}
 static void sprite(GuiGraphics graphics,String name,int x,int y,int w,int h){graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID,"ui/"+name),x,y,w,h);}
 private static void push(GuiGraphics graphics,float x,float y,float scale){graphics.pose().pushMatrix();graphics.pose().translate(x,y);graphics.pose().scale(scale,scale);}
 private static void pop(GuiGraphics graphics){graphics.pose().popMatrix();}
 static void label(GuiGraphics graphics,Font font,Component text,int x,int y,int w,int h){
  var lines=font.split(text,w-6);float scale=Math.min(1f,(float)(h-4)/Math.max(1,lines.size()*font.lineHeight));
  if(scale<1f)lines=font.split(text,Math.max(1,(int)((w-6)/scale)));
  float lineY=y+(h-lines.size()*font.lineHeight*scale)/2f;
  for(var line:lines){push(graphics,x+(w-font.width(line)*scale)/2f,lineY,scale);graphics.drawString(font,line,0,0,0xFF141414,false);pop(graphics);lineY+=font.lineHeight*scale;}
 }
 static void singleLineLabel(GuiGraphics graphics,Font font,Component text,int x,int y,int w,int h){
  float scale=Math.min(1f,(float)(w-6)/Math.max(1,font.width(text)));push(graphics,x+(w-font.width(text)*scale)/2f,y+(h-font.lineHeight*scale)/2f,scale);graphics.drawString(font,text,0,0,0xFF141414,false);pop(graphics);
 }
 static final class GrayButton extends Button {
  private final boolean slot;private boolean pressed;private boolean singleLine;
  GrayButton singleLine(){singleLine=true;return this;}
  GrayButton(int x,int y,int w,int h,Component message,OnPress action,boolean slot){super(x,y,w,h,message,action,DEFAULT_NARRATION);this.slot=slot;if(!slot)setTooltip(Tooltip.create(message));}
  @Override public void onClick(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){pressed=true;super.onClick(event,doubleClick);}
  @Override public void onRelease(net.minecraft.client.input.MouseButtonEvent event){pressed=false;super.onRelease(event);}
  @Override protected void renderWidget(GuiGraphics graphics,int mouseX,int mouseY,float delta){
   String image=slot?"inventory_slot":pressed?"button_pressed":active&&isHoveredOrFocused()?"button_hover":"button";
   sprite(graphics,image,getX(),getY(),getWidth(),getHeight());
   if(slot&&active&&isHoveredOrFocused())graphics.fill(getX()+1,getY()+1,getX()+getWidth()-1,getY()+getHeight()-1,0x40FFFFFF);
   if(!active&&!slot)graphics.fill(getX()+2,getY()+2,getX()+getWidth()-2,getY()+getHeight()-2,0x50707070);
   if(!slot){if(singleLine)singleLineLabel(graphics,Minecraft.getInstance().font,getMessage(),getX(),getY(),getWidth(),getHeight());else label(graphics,Minecraft.getInstance().font,getMessage(),getX(),getY(),getWidth(),getHeight());}
  }
 }
}
