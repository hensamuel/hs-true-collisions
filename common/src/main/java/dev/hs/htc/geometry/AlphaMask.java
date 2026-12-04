package dev.hs.htc.geometry;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** Máscara binária da textura vanilla; coordenadas de texel, não de bloco. */
public final class AlphaMask {
    public record Rect(int x0,int y0,int x1,int y1) {}
    private final int width,height;
    private final boolean[][] solid;
    public AlphaMask(boolean[][] pixels) {
        if(pixels.length==0||pixels[0].length==0) throw new IllegalArgumentException("Máscara vazia");
        height=pixels.length;width=pixels[0].length;
        solid=new boolean[height][width];
        for(int y=0;y<height;y++) {
            if(pixels[y].length!=width) throw new IllegalArgumentException("Máscara irregular");
            solid[y]=pixels[y].clone();
        }
    }
    public int width(){return width;}
    public int height(){return height;}
    public boolean solid(int x,int y){return x>=0&&x<width&&y>=0&&y<height&&solid[y][x];}
    public static AlphaMask read(Reader reader) throws IOException {
        var input=new BufferedReader(reader);
        String header=input.readLine();
        if(header==null) throw new IOException("Máscara ausente");
        String[] size=header.split(" ");
        if(size.length!=2) throw new IOException("Cabeçalho inválido");
        int w=Integer.parseInt(size[0]),h=Integer.parseInt(size[1]);
        if(w<1||h<1||w>2048||h>2048) throw new IOException("Dimensões inválidas");
        boolean[][] bits=new boolean[h][w];
        for(int y=0;y<h;y++) {
            String row=input.readLine();
            if(row==null||row.length()!=w) throw new IOException("Linha inválida");
            for(int x=0;x<w;x++) {
                char c=row.charAt(x);
                if(c!='0'&&c!='1') throw new IOException("Pixel inválido");
                bits[y][x]=c=='1';
            }
        }
        return new AlphaMask(bits);
    }
    /** Retângulos disjuntos, sem preencher nenhum pixel transparente. */
    public List<Rect> rectangles(int x0,int y0,int x1,int y1) {
        if(x0<0||y0<0||x1>width||y1>height||x0>=x1||y0>=y1)
            throw new IllegalArgumentException("Região UV inválida");
        boolean[][] used=new boolean[y1-y0][x1-x0];
        var out=new ArrayList<Rect>();
        for(int y=y0;y<y1;y++) for(int x=x0;x<x1;x++) {
            if(!solid(x,y)||used[y-y0][x-x0]) continue;
            int end=x+1;
            while(end<x1&&solid(end,y)&&!used[y-y0][end-x0]) end++;
            int bottom=y+1;
            outer: while(bottom<y1) {
                for(int i=x;i<end;i++) if(!solid(i,bottom)||used[bottom-y0][i-x0]) break outer;
                bottom++;
            }
            for(int j=y;j<bottom;j++) for(int i=x;i<end;i++) used[j-y0][i-x0]=true;
            out.add(new Rect(x,y,end,bottom));
        }
        return List.copyOf(out);
    }
}
