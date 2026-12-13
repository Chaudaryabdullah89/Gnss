# Copies cad.js and road.js into index.html between their marks (run after editing either).
import re,sys
p='app/src/main/assets/index.html'; s=open(p).read()
for name,mark in [('cad','cad'),('road','road'),('xsec','xsec')]:
    src=open(f'app/src/main/assets/{name}.js').read()
    blk=src[src.index(f'/*{mark}:start*/'):src.index(f'/*{mark}:end*/')+len(f'/*{mark}:end*/')]
    a=f'/*{mark}:start*/'; b=f'/*{mark}:end*/'
    if a in s: s=s[:s.index(a)]+blk+s[s.index(b)+len(b):]
    else:
        anchor='/*road:end*/' if mark=='xsec' else '/*cad:end*/'; s=s.replace(anchor,anchor+'\n'+blk,1)
open(p,'w').write(s)
print('synced')
