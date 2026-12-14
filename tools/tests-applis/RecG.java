package harness;
// GENERE par Gen.java : Graphics2D qui delegue tout et enregistre la position des textes dessines
@SuppressWarnings({"deprecation","unchecked"})
public final class RecG extends java.awt.Graphics2D {
 final java.awt.Graphics2D d; final java.util.List<Object[]> out;
 public RecG(java.awt.Graphics2D d, java.util.List<Object[]> out){this.d=d;this.out=out;}
 void rec(String t,double x,double y){ java.awt.FontMetrics fm=d.getFontMetrics(); java.awt.geom.Rectangle2D r=new java.awt.geom.Rectangle2D.Double(x,y-fm.getAscent(),fm.stringWidth(t),fm.getAscent()+fm.getDescent()); out.add(new Object[]{t,d.getTransform().createTransformedShape(r).getBounds()}); }
 public void scale(double a0,double a1){d.scale(a0,a1);}
 public void fill(java.awt.Shape a0){d.fill(a0);}
 public void transform(java.awt.geom.AffineTransform a0){d.transform(a0);}
 public void rotate(double a0){d.rotate(a0);}
 public void rotate(double a0,double a1,double a2){d.rotate(a0,a1,a2);}
 public boolean hit(java.awt.Rectangle a0,java.awt.Shape a1,boolean a2){return d.hit(a0,a1,a2);}
 public java.awt.Paint getPaint(){return d.getPaint();}
 public void setPaint(java.awt.Paint a0){d.setPaint(a0);}
 public void draw(java.awt.Shape a0){d.draw(a0);}
 public void drawImage(java.awt.image.BufferedImage a0,java.awt.image.BufferedImageOp a1,int a2,int a3){d.drawImage(a0,a1,a2,a3);}
 public boolean drawImage(java.awt.Image a0,java.awt.geom.AffineTransform a1,java.awt.image.ImageObserver a2){return d.drawImage(a0,a1,a2);}
 public void drawRenderedImage(java.awt.image.RenderedImage a0,java.awt.geom.AffineTransform a1){d.drawRenderedImage(a0,a1);}
 public void drawRenderableImage(java.awt.image.renderable.RenderableImage a0,java.awt.geom.AffineTransform a1){d.drawRenderableImage(a0,a1);}
 public void drawGlyphVector(java.awt.font.GlyphVector a0,float a1,float a2){d.drawGlyphVector(a0,a1,a2);}
 public java.awt.GraphicsConfiguration getDeviceConfiguration(){return d.getDeviceConfiguration();}
 public void setComposite(java.awt.Composite a0){d.setComposite(a0);}
 public void setStroke(java.awt.Stroke a0){d.setStroke(a0);}
 public void setRenderingHint(java.awt.RenderingHints.Key a0,java.lang.Object a1){d.setRenderingHint(a0,a1);}
 public java.lang.Object getRenderingHint(java.awt.RenderingHints.Key a0){return d.getRenderingHint(a0);}
 public void setRenderingHints(java.util.Map a0){d.setRenderingHints(a0);}
 public void addRenderingHints(java.util.Map a0){d.addRenderingHints(a0);}
 public java.awt.RenderingHints getRenderingHints(){return d.getRenderingHints();}
 public void translate(double a0,double a1){d.translate(a0,a1);}
 public void translate(int a0,int a1){d.translate(a0,a1);}
 public void shear(double a0,double a1){d.shear(a0,a1);}
 public void setTransform(java.awt.geom.AffineTransform a0){d.setTransform(a0);}
 public java.awt.geom.AffineTransform getTransform(){return d.getTransform();}
 public java.awt.Composite getComposite(){return d.getComposite();}
 public void setBackground(java.awt.Color a0){d.setBackground(a0);}
 public java.awt.Color getBackground(){return d.getBackground();}
 public java.awt.Stroke getStroke(){return d.getStroke();}
 public void clip(java.awt.Shape a0){d.clip(a0);}
 public java.awt.font.FontRenderContext getFontRenderContext(){return d.getFontRenderContext();}
 public void drawString(java.lang.String a0,float a1,float a2){rec(a0,a1,a2); d.drawString(a0,a1,a2);}
 public void drawString(java.text.AttributedCharacterIterator a0,float a1,float a2){d.drawString(a0,a1,a2);}
 public void drawString(java.text.AttributedCharacterIterator a0,int a1,int a2){d.drawString(a0,a1,a2);}
 public void drawString(java.lang.String a0,int a1,int a2){rec(a0,a1,a2); d.drawString(a0,a1,a2);}
 public java.awt.Graphics create(){return new RecG((java.awt.Graphics2D)d.create(),out);}
 public void setColor(java.awt.Color a0){d.setColor(a0);}
 public void dispose(){d.dispose();}
 public java.awt.Color getColor(){return d.getColor();}
 public void fillRect(int a0,int a1,int a2,int a3){d.fillRect(a0,a1,a2,a3);}
 public boolean drawImage(java.awt.Image a0,int a1,int a2,int a3,int a4,java.awt.image.ImageObserver a5){return d.drawImage(a0,a1,a2,a3,a4,a5);}
 public boolean drawImage(java.awt.Image a0,int a1,int a2,int a3,int a4,java.awt.Color a5,java.awt.image.ImageObserver a6){return d.drawImage(a0,a1,a2,a3,a4,a5,a6);}
 public boolean drawImage(java.awt.Image a0,int a1,int a2,java.awt.Color a3,java.awt.image.ImageObserver a4){return d.drawImage(a0,a1,a2,a3,a4);}
 public boolean drawImage(java.awt.Image a0,int a1,int a2,java.awt.image.ImageObserver a3){return d.drawImage(a0,a1,a2,a3);}
 public boolean drawImage(java.awt.Image a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8,java.awt.Color a9,java.awt.image.ImageObserver a10){return d.drawImage(a0,a1,a2,a3,a4,a5,a6,a7,a8,a9,a10);}
 public boolean drawImage(java.awt.Image a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8,java.awt.image.ImageObserver a9){return d.drawImage(a0,a1,a2,a3,a4,a5,a6,a7,a8,a9);}
 public void clipRect(int a0,int a1,int a2,int a3){d.clipRect(a0,a1,a2,a3);}
 public java.awt.Font getFont(){return d.getFont();}
 public java.awt.FontMetrics getFontMetrics(java.awt.Font a0){return d.getFontMetrics(a0);}
 public void drawLine(int a0,int a1,int a2,int a3){d.drawLine(a0,a1,a2,a3);}
 public void drawPolygon(int[] a0,int[] a1,int a2){d.drawPolygon(a0,a1,a2);}
 public void fillPolygon(int[] a0,int[] a1,int a2){d.fillPolygon(a0,a1,a2);}
 public java.awt.Rectangle getClipBounds(){return d.getClipBounds();}
 public void setPaintMode(){d.setPaintMode();}
 public void setXORMode(java.awt.Color a0){d.setXORMode(a0);}
 public void setFont(java.awt.Font a0){d.setFont(a0);}
 public void setClip(java.awt.Shape a0){d.setClip(a0);}
 public void setClip(int a0,int a1,int a2,int a3){d.setClip(a0,a1,a2,a3);}
 public java.awt.Shape getClip(){return d.getClip();}
 public void copyArea(int a0,int a1,int a2,int a3,int a4,int a5){d.copyArea(a0,a1,a2,a3,a4,a5);}
 public void clearRect(int a0,int a1,int a2,int a3){d.clearRect(a0,a1,a2,a3);}
 public void drawRoundRect(int a0,int a1,int a2,int a3,int a4,int a5){d.drawRoundRect(a0,a1,a2,a3,a4,a5);}
 public void fillRoundRect(int a0,int a1,int a2,int a3,int a4,int a5){d.fillRoundRect(a0,a1,a2,a3,a4,a5);}
 public void drawOval(int a0,int a1,int a2,int a3){d.drawOval(a0,a1,a2,a3);}
 public void fillOval(int a0,int a1,int a2,int a3){d.fillOval(a0,a1,a2,a3);}
 public void drawArc(int a0,int a1,int a2,int a3,int a4,int a5){d.drawArc(a0,a1,a2,a3,a4,a5);}
 public void fillArc(int a0,int a1,int a2,int a3,int a4,int a5){d.fillArc(a0,a1,a2,a3,a4,a5);}
 public void drawPolyline(int[] a0,int[] a1,int a2){d.drawPolyline(a0,a1,a2);}
}
