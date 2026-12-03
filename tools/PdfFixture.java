package org.scanwhirl.app;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;

public class PdfFixture {
    public static void main(String[] args) throws Exception {
        try (JpegPdf pdf=new JpegPdf(new BufferedOutputStream(new FileOutputStream(args[0])))) {
            for(int p=1;p<=2;p++){
                int w=1600,h=2200;
                BufferedImage img=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
                int[] pixels=new int[w*h];Random rand=new Random(p);
                for(int i=0;i<pixels.length;i++){int v=210+rand.nextInt(46);pixels[i]=(v<<16)|(v<<8)|v;}
                img.setRGB(0,0,w,h,pixels,0,w);
                Graphics2D g=img.createGraphics();
                g.setColor(new Color(16, 66, 57));
                g.fillRoundRect(110,110,1380,290,26,26);
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif",Font.BOLD,82));g.drawString("Practice application",164,245);
                g.setFont(new Font("SansSerif",Font.PLAIN,42));g.drawString("Fictional sample · Page "+p,170,322);
                g.setColor(new Color(28,47,41));
                for(int i=0;i<20;i++)g.drawString("Sample text for a readability check.",150,555+i*66);
                g.dispose();
                ByteArrayOutputStream jpeg=new ByteArrayOutputStream();
                if(!ImageIO.write(img,"JPEG",jpeg))throw new IOException("JPEG unavailable");
                pdf.page(jpeg.toByteArray(),w,h,595,842,1f);
            }
            pdf.finish();
        }
    }
}
