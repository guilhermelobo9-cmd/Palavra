# Schemas Room
O plugin `androidx.room` gera `br.com.palavra.data.local.PalavraDatabase/1.json` na primeira compilação bem-sucedida. O JSON deve ser versionado no Git antes de qualquer alteração do schema. Não foi fabricado um JSON nem um identity hash sem o compilador Room.

Ao subir para v2: preservar 1.json, criar `Migration(1, 2)`, adicionar a `Migrations.ALL`, incrementar a versão, gerar 2.json, testar via MigrationTestHelper e revisar dados preservados. Não usar fallback destrutivo.
