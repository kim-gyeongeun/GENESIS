"""Educational priority classifier. Synthetic labels only; not real user data.
Run: python -m pip install numpy; python ml/train_priority.py
The model is a 3->12->8->3 MLP with ReLU and softmax, trained with cross entropy.
"""
import numpy as np
import json
from pathlib import Path
rng=np.random.default_rng(42)
N=6000
days=rng.integers(-7,31,N); importance=rng.integers(1,4,N); minutes=rng.integers(10,241,N)
X=np.column_stack([np.clip(days,-7,30)/30,(importance-1)/2,np.clip(minutes,10,240)/240])
# Artificial teacher rule, used to demonstrate neural-network training, not human priority.
score=np.where(days<0,3.0,np.maximum(0, 2.6-days*.23)) + .85*(importance-1) + .4*(minutes/240)
y=np.where(score>=2.8,2,np.where(score>=1.45,1,0))
idx=rng.permutation(N); train,test=idx[:4800],idx[4800:]
W=[rng.normal(0,.35,(3,12)),rng.normal(0,.25,(12,8)),rng.normal(0,.25,(8,3))]; b=[np.zeros(12),np.zeros(8),np.zeros(3)]
def forward(x):
    h1=np.maximum(0,x@W[0]+b[0]); h2=np.maximum(0,h1@W[1]+b[1]); z=h2@W[2]+b[2]; z-=z.max(axis=1,keepdims=True); p=np.exp(z); p/=p.sum(axis=1,keepdims=True); return h1,h2,p
for epoch in range(220):
    for batch in np.array_split(rng.permutation(train),48):
        x=X[batch]; h1,h2,p=forward(x); delta=p.copy(); delta[np.arange(len(batch)),y[batch]]-=1; delta/=len(batch)
        d2=(delta@W[2].T)*(h2>0); d1=(d2@W[1].T)*(h1>0)
        dw=[x.T@d1,h1.T@d2,h2.T@delta]; db=[d1.sum(0),d2.sum(0),delta.sum(0)]
        for i in range(3): W[i]-=.06*dw[i]; b[i]-=.06*db[i]
accuracy=float((forward(X[test])[2].argmax(1)==y[test]).mean()); train_acc=float((forward(X[train])[2].argmax(1)==y[train]).mean())
model={'weights':[w.round(7).tolist() for w in W],'biases':[v.round(7).tolist() for v in b],'accuracy':accuracy,'trainAccuracy':train_acc,'train':len(train),'test':len(test),'source':'synthetic teacher rule'}
root=Path(__file__).resolve().parents[1]; (root/'ml'/'priority_model.json').write_text(json.dumps(model,indent=2),encoding='utf-8')
# Update the embedded mobile model so inference works offline without external dependencies.
p=root/'app/src/main/assets/index.html'; s=p.read_text(encoding='utf-8'); import re
replacement='const PRIORITY_MODEL = '+json.dumps(model,separators=(',',':'))+'; // PRIORITY_MODEL_END'
if 'const PRIORITY_MODEL =' in s:
    s=re.sub(r'const PRIORITY_MODEL = .*?; // PRIORITY_MODEL_END',lambda _:replacement,s)
else: s=s.replace("const icons=",replacement+'\nconst icons=',1)
p.write_text(s,encoding='utf-8')
print(f'Train accuracy: {train_acc:.2%}; held-out synthetic test accuracy: {accuracy:.2%}')
