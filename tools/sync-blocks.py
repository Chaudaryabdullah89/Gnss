# Copies cad.js, road.js, xsec.js, stake.js, sat.js, geo.js, imagery.js and cloud.js into index.html between their marks (run after editing any).
import re,sys
p='app/src/main/assets/index.html'; s=open(p).read()
for name,mark in [('cad','cad'),('road','road'),('xsec','xsec'),('stake','stake'),('sat','sat'),('geo','geo'),('imagery','img'),('cloud','cloud')]:
    src=open(f'app/src/main/assets/{name}.js').read()
    blk=src[src.index(f'/*{mark}:start*/'):src.index(f'/*{mark}:end*/')+len(f'/*{mark}:end*/')]
    a=f'/*{mark}:start*/'; b=f'/*{mark}:end*/'
    if a in s: s=s[:s.index(a)]+blk+s[s.index(b)+len(b):]
    else:
        anchor={'xsec':'/*road:end*/','stake':'/*xsec:end*/','sat':'/*stake:end*/','geo':'/*sat:end*/','img':'/*geo:end*/','cloud':'/*img:end*/'}.get(mark,'/*cad:end*/'); s=s.replace(anchor,anchor+'\n'+blk,1)
open(p,'w').write(s)
print('synced')
