import io,subprocess
for f in ['docs/LEGACY_MAPPING.md','tools/migration/scripts/generate-t127g-deferred-adjudication.ps1']:
    s=io.open(f,encoding='utf-8').read()
    # 保留双方：按冲突块拆，ours+theirs 都留（ours 前 theirs 后）
    out=[];i=0
    while True:
        a=s.find('<<<<<<<',i)
        if a<0: out.append(s[i:]);break
        out.append(s[i:a])
        m=s.find('=======',a); e=s.find('>>>>>>>',m)
        ours=s[a+7:m].lstrip('\n'); theirs=s[m+7:e].lstrip('\n')
        out.append(theirs); out.append('\n'); out.append(ours)
        i=e+8
    io.open(f,'w',encoding='utf-8',newline='').write(''.join(out))
    print('resolved',f)
