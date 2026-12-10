"""Local lexical retrieval (BM25) for GenAI test-design context. No API key, stdlib only."""
import argparse, collections, json, math, re, unicodedata
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]/'business-rules'
def tokens(text):
    s=unicodedata.normalize('NFKD',text.casefold().replace('đ','d'))
    return re.findall(r'[a-z0-9]+',''.join(c for c in s if not unicodedata.combining(c)))
def retrieve(query,k=4):
    docs=[(p.name,p.read_text(encoding='utf8')) for p in sorted(ROOT.glob('BR*.md'))]
    if not docs: raise RuntimeError('No business rules')
    counts=[collections.Counter(tokens(t)) for _,t in docs]; sizes=[sum(x.values()) for x in counts]; avg=sum(sizes)/len(sizes)
    q=set(tokens(query)); df={term:sum(term in c for c in counts) for term in q}; scored=[]
    for (name,txt),c,size in zip(docs,counts,sizes):
        score=0.0
        for term in q:
            tf=c[term]
            if tf:
                idf=math.log(1+(len(docs)-df[term]+.5)/(df[term]+.5));score+=idf*(tf*2.2)/(tf+1.2*(.25+.75*size/avg))
        if score>0: scored.append({'file':name,'score':round(score,6),'context':txt})
    return sorted(scored,key=lambda a:(-a['score'],a['file']))[:k]
def prompt(query,hits):
    return ('Bạn là QA Java. Chỉ dùng các đoạn truy xuất dưới đây để rà soát Test Plan và Test Case. '
            'Giữ ID BR và nguồn; thiết kế EP/BVA/DT/ST; mỗi ca có ID, tiền điều kiện, data, steps, expected, priority. '
            'Không tự đặt nghiệp vụ; thông tin thiếu đánh dấu cần xác nhận. Không ghi PASS nếu chưa chạy.\n'
            'Yêu cầu: '+query+'\n\n'+'\n---\n'.join(h['context'] for h in hits))
if __name__=='__main__':
    a=argparse.ArgumentParser();a.add_argument('query');a.add_argument('--top-k',type=int,default=4);a.add_argument('--json',action='store_true');args=a.parse_args();hits=retrieve(args.query,args.top_k)
    print(json.dumps({'query':args.query,'retrieved':hits,'prompt':prompt(args.query,hits)},ensure_ascii=False,indent=2) if args.json else prompt(args.query,hits))
