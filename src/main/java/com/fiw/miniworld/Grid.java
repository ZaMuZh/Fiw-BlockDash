package com.fiw.miniworld;
final class Grid {
    static final int N=64, SIZE=N*N*N, LIMIT=65536;
    static final double STEP=1.0/N, EPS=1e-6;
    static int index(int x,int y,int z){return (x<<12)|(y<<6)|z;}
    static int x(int i){return (i>>12)&63;}
    static int y(int i){return (i>>6)&63;}
    static int z(int i){return i&63;}
    static int global(double v){return (int)Math.floor(v*N);}
    static int host(int v){return Math.floorDiv(v,N);}
    static int local(int v){return Math.floorMod(v,N);}
    static int adjacent(int i,int dx,int dy,int dz){
        int x=x(i)+dx,y=y(i)+dy,z=z(i)+dz;
        return x<0||y<0||z<0||x>=N||y>=N||z>=N?-1:index(x,y,z);
    }
}
