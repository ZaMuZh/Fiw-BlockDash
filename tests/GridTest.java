package com.fiw.miniworld;
public final class GridTest{
 public static void main(String[] args){
  for(int x=0;x<64;x++)for(int y=0;y<64;y++)for(int z=0;z<64;z++){
   int i=Grid.index(x,y,z);
   if(Grid.x(i)!=x||Grid.y(i)!=y||Grid.z(i)!=z)throw new AssertionError("index");
  }
  for(int i=-1000;i<=1000;i++)if(Grid.host(i)*64+Grid.local(i)!=i)throw new AssertionError("negative coordinates");
  if(Grid.adjacent(Grid.index(63,0,0),1,0,0)!=-1)throw new AssertionError("wrap");
  if(Grid.global(-Grid.EPS)!=-1||Grid.global(1-Grid.EPS)!=63||Grid.global(1+Grid.EPS)!=64)throw new AssertionError("boundary");
  System.out.println("PASS: 262144 grid addresses, negative coordinates, cell boundaries");
 }
}
