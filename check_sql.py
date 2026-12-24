"""Smoke test SQL via SQLite desktop; not an Android/Room test."""
import sqlite3, re
from pathlib import Path
con=sqlite3.connect(':memory:')
con.executescript('''PRAGMA foreign_keys=ON;
CREATE TABLE Deck(id INTEGER PRIMARY KEY, nome TEXT NOT NULL, idiomaOrigem TEXT NOT NULL, idiomaDestino TEXT NOT NULL, isPremium INTEGER NOT NULL, isImportado INTEGER NOT NULL);
CREATE TABLE Word(id INTEGER PRIMARY KEY, deckId INTEGER NOT NULL REFERENCES Deck(id) ON DELETE RESTRICT, termo TEXT NOT NULL, traducao TEXT NOT NULL, exemplo TEXT, classeGramatical TEXT, tags TEXT NOT NULL);
CREATE TABLE ReviewState(wordId INTEGER PRIMARY KEY REFERENCES Word(id) ON DELETE CASCADE, intervaloDias INTEGER NOT NULL, fatorFacilidade REAL NOT NULL, proximaRevisao INTEGER NOT NULL, ultimaAvaliacao TEXT, contadorAcertos INTEGER NOT NULL, contadorErros INTEGER NOT NULL, isDificil INTEGER NOT NULL);
CREATE TABLE Session(id INTEGER PRIMARY KEY, iniciadaEm INTEGER NOT NULL, cartoesRespondidos INTEGER NOT NULL, acertos INTEGER NOT NULL, deckId INTEGER NOT NULL REFERENCES Deck(id) ON DELETE RESTRICT, cicloId TEXT NOT NULL UNIQUE, encerradaEm INTEGER);
CREATE TABLE SessionCard(id INTEGER PRIMARY KEY, sessionId INTEGER NOT NULL REFERENCES Session(id) ON DELETE CASCADE, wordId INTEGER NOT NULL REFERENCES Word(id) ON DELETE RESTRICT, posicao INTEGER NOT NULL, reveladoEm INTEGER, respondidoEm INTEGER, avaliacao TEXT, estado TEXT NOT NULL, UNIQUE(sessionId,posicao), UNIQUE(sessionId,wordId));
INSERT INTO Deck VALUES (1,'Deck','pt-BR','en-US',0,0);
INSERT INTO Word VALUES (1,1,'achieve','alcançar','achieve goals','verb','[]'),(2,1,'seek','buscar',NULL,NULL,'[]');
INSERT INTO ReviewState VALUES (1,0,2.5,0,NULL,0,0,0),(2,1,2.5,0,'ERREI',0,1,1);
INSERT INTO Session VALUES (1,0,0,0,1,'cycle1',NULL);
INSERT INTO SessionCard VALUES (1,1,1,0,NULL,NULL,NULL,'PENDENTE');''')
source=(Path(__file__).parent/'app/src/main/kotlin/br/com/palavra/data/local/dao/Daos.kt').read_text()
queries=[a or b for a,b in re.findall(r'@Query\((?:"""(.*?)"""|"([^"\n]*)")\)',source,re.S)]
for sql in queries:
    params={key:1 for key in re.findall(r':(\w+)',sql)}
    con.execute('EXPLAIN '+sql,params).fetchall()
print(f'{len(queries)} consultas DAO analisadas pelo SQLite sem erro de sintaxe ou coluna.')
def query(fragment): return next(q for q in queries if fragment in q)
assert con.execute(query('SELECT r.wordId'),dict(deckId=1,now=1,limit=3)).fetchall()==[(2,),(1,)]
cur=con.execute(query('w.classeGramatical FROM'),dict(sessionId=1)); assert 'traducao' not in [x[0] for x in cur.description]
answer=query('w.traducao FROM')
assert con.execute(answer,dict(id=1)).fetchone() is None
assert con.execute(query("SET estado = 'REVELADO'"),dict(id=1,now=2)).rowcount==1
assert con.execute(answer,dict(id=1)).fetchone()[2]=='alcançar'
rate=query("SET estado = 'RESPONDIDO'")
assert con.execute(rate,dict(id=1,now=3,rating='ERREI')).rowcount==1
assert con.execute(rate,dict(id=1,now=4,rating='ERREI')).rowcount==0
assert con.execute(answer,dict(id=1)).fetchone() is None
try:
    con.execute("INSERT INTO Session VALUES(2,0,0,0,1,'cycle1',NULL)")
except sqlite3.IntegrityError: pass
else: raise AssertionError('ciclo duplicado')
print('Smoke test: prioridade difícil, projeção sem tradução, revelação, avaliação única e ciclo único: OK.')

# Stage 3: real DAO query, difficult vs ordinary, exact due boundary, deck isolation and limit.
con.executescript('''
INSERT INTO Deck VALUES (2,'Other','pt-BR','en-US',0,0);
INSERT INTO Word VALUES (3,1,'three','três',NULL,NULL,'[]'),(4,1,'four','quatro',NULL,NULL,'[]'),(5,1,'five','cinco',NULL,NULL,'[]'),(6,2,'six','seis',NULL,NULL,'[]');
INSERT INTO ReviewState VALUES (3,1,2.5,100,'ERREI',0,1,1),(4,1,2.5,101,'ERREI',0,1,1),(5,1,2.5,100,'ERREI',0,1,1),(6,1,2.5,0,'ERREI',0,1,1);
''')
due=query('SELECT r.wordId')
def eligible(now,limit=10): return [r[0] for r in con.execute(due,dict(deckId=1,now=now,limit=limit))]
assert eligible(99)==[2,1]
assert eligible(100)==[2,3,5,1]
assert eligible(101)==[2,3,5,4,1]
assert eligible(101,3)==[2,3,5]
# Reproduce an already-rated word reaching 7 days and losing its difficult flag.
con.execute('UPDATE ReviewState SET intervaloDias=7, isDificil=0, proximaRevisao=200 WHERE wordId=2')
assert eligible(199)==[3,5,4,1]
assert eligible(200)==[3,5,4,1,2]
print('Stage 3: 6 queue assertions passed (due boundary, stable ties, deck isolation, cap, recovery).')

# Stage 5: read-only statistics projections using the actual DAO queries.
vocab=query('AS novas')
events=query('AS timestamp')
con.execute('UPDATE ReviewState SET intervaloDias=120 WHERE wordId=3')
assert con.execute(vocab,dict(deckId=1)).fetchone()==(4,1,1)
assert con.execute(vocab,dict(deckId=2)).fetchone()==(1,0,0)
assert con.execute(vocab,dict(deckId=99)).fetchone()==(0,0,0)
con.executescript('''
INSERT INTO Session VALUES (2,0,3,1,1,'stats',10),(3,0,1,1,2,'other',10),(4,0,0,0,1,'pending',NULL),(5,0,1,1,1,'future',20);
INSERT INTO SessionCard VALUES (2,2,2,0,1,5,'ACERTEI','RESPONDIDO'),(3,2,3,1,1,6,'QUASE','RESPONDIDO'),(4,2,4,2,1,7,'ERREI','RESPONDIDO'),(5,3,6,0,1,5,'ACERTEI','RESPONDIDO'),(6,4,5,0,NULL,NULL,NULL,'PENDENTE'),(7,4,4,1,1,NULL,NULL,'ADIADO'),(8,4,3,2,1,NULL,NULL,'REVELADO'),(9,5,1,0,1,20,'ACERTEI','RESPONDIDO');
''')
assert con.execute(events,dict(deckId=1,now=7)).fetchall()==[(7,'ERREI'),(6,'QUASE'),(5,'ACERTEI'),(3,'ERREI')]
assert con.execute(events,dict(deckId=2,now=7)).fetchall()==[(5,'ACERTEI')]
assert con.execute(events,dict(deckId=99,now=7)).fetchall()==[]
assert con.execute(events,dict(deckId=1,now=2)).fetchall()==[]
assert con.execute(events,dict(deckId=1,now=20)).fetchall()[0]==(20,'ACERTEI')
con.execute('UPDATE ReviewState SET intervaloDias=1 WHERE wordId=3')
assert con.execute(vocab,dict(deckId=1)).fetchone()==(5,0,1)
print('Stage 5: 9 statistics assertions passed (counts, deck isolation, ratings, time boundary, empty deck, regression).')

# Stage 6: one shared projection and conditional transition for all surfaces.
# Reuse exactly the same queries a widget and activity call through the repository.
con.executescript('''
INSERT INTO Session VALUES (6,30,0,0,1,'widget-cycle',NULL);
INSERT INTO SessionCard VALUES (10,6,1,0,NULL,NULL,NULL,'PENDENTE'),(11,6,2,1,NULL,NULL,NULL,'PENDENTE'),(12,6,3,2,NULL,NULL,NULL,'PENDENTE');
''')
stim=query('w.classeGramatical FROM')
assert con.execute(stim,dict(sessionId=6)).fetchone()[0]==10
assert con.execute(answer,dict(id=10)).fetchone() is None
assert con.execute(query("SET estado = 'REVELADO'"),dict(id=10,now=31)).rowcount==1
assert con.execute(answer,dict(id=10)).fetchone()[2]=='alcançar'
assert con.execute(rate,dict(id=10,now=32,rating='ACERTEI')).rowcount==1
assert con.execute(rate,dict(id=10,now=33,rating='ERREI')).rowcount==0
assert con.execute(stim,dict(sessionId=6)).fetchone()[0]==11
assert con.execute(answer,dict(id=11)).fetchone() is None
assert con.execute(answer,dict(id=10)).fetchone() is None
print('Stage 6: 9 SQL assertions passed (shared stimulus, reveal gate, single rating, next card hidden).')

# 0.10.0: practice filters are read-only and preserve deck boundaries.
practice=query("SELECT w.* FROM Word")
assert len(con.execute(practice,dict(deckId=1,difficult=0)).fetchall()) == 5
assert {x[0] for x in con.execute(practice,dict(deckId=1,difficult=1))} == {3,4,5}
assert {x[0] for x in con.execute(practice,dict(deckId=2,difficult=1))} == {6}
assert not con.execute(practice,dict(deckId=999,difficult=0)).fetchall()
print('0.10.0: 4 practice SQL assertions passed.')

# 0.15.0: exposure candidates skip mastered words and keep deck isolation.
exposure=query('intervaloDias < 120')
con.execute('UPDATE ReviewState SET intervaloDias=120 WHERE wordId=1')
assert {row[0] for row in con.execute(exposure, {'deckIds':1})} == {2,3,4,5}
assert {row[0] for row in con.execute(exposure, {'deckIds':2})} == {6}
print('0.15.0: exposure candidates exclude mastered words.')
