# HS True Collisions (HTC)

**Colisões fiéis à geometria do Minecraft.**

by HS_Artist

Projeto independente para Minecraft Java 26.3, com Fabric, NeoForge e Forge como alvos nativos. Português brasileiro é o idioma prioritário.

## 0.10.1-dev — experimental

- Primeiro protótipo: cercas de madeira vanilla, com poste e duas barras por conexão; altura física de um bloco.
- Geometria compartilhada, cache de 16 combinações e integração por Mixin nos três loaders.
- Muros vanilla: colisão física usa a forma de seleção, incluindo conexões e alturas.
- Portões abertos e fechados: postes, folhas, barras e vãos, com 16 combinações de direção, abertura e encaixe no muro. Abertos têm colisão física vazia, igual ao vanilla, mas mantêm a seleção detalhada.
- Captura experimental dos volumes do modelo base animado no cliente para mobs que usam LivingEntityRenderer, sem lista fixa: mira e F3+B utilizam os cubos visíveis, pivôs hierárquicos, rotação nos três eixos, escala e deformações reais. Inclui modelos de filhotes quando capturados. Cache local temporário; fallback para perfis anteriores.
- Jogadores: captura do modelo base animado clássico/slim para F3+B e seleção cliente, excluindo a camada cosmética da skin. Perfil comum experimental de seis partes para flechas e ataques por raio quando em pé/agachado, sem itens nas mãos, sem balanço de ataque nem transição de nado; o servidor usa braços clássicos conservadores e fallback vanilla nas demais poses. Não modifica física, atributos, alcance ou dano por membro. Desative com `-Dhtc.precisePlayers=false` em ambos os lados; `-Dhtc.playerCombatProfile=false` desliga somente o perfil comum.
- Cabeças de humanoides: exclui a peça decorativa hat e seus descendentes (incluindo a aba do chapéu de aldeões), mantendo nariz e outras partes anatômicas.
- Ender Dragon: a aproximação laranja da 0.6.0 foi rejeitada após comparação visual. No singleplayer, mira, flechas e ataques por raio usam uma instância separada do modelo vanilla, avaliada com histórico de voo e dados do tick da entidade no próprio mundo. O servidor integrado não usa geometria capturada da renderização cliente. Em servidor dedicado/remoto, os alvos vanilla permanecem como fallback. F3+B padrão: ciano = volumes da avaliação de combate local por tick, quando disponíveis. Se o avaliador não estiver ativo, mantém a visualização vanilla e a captura interpolada ciano, quando disponível.
- Servidor e projéteis: perfis aproximados de Creeper, zumbi, husk, esqueleto, stray, bogged, porco, vaca, coguvaca, ovelha, galinha em terra e Enderman adultos; demais estados/mobs usam AABB. Nenhuma geometria enviada pelo cliente é aceita como autoridade.
- Asas do Ender Dragon: membranas planas recortadas pela máscara alfa vanilla e UVs reais dos quads, no mesmo extrator usado para F3+B e combate local. Sem alteração do servidor dedicado. Desative com `-Dhtc.dragonWingAlpha=false` se necessário.
- Portas e alçapões vanilla: recortes internos derivados do alfa das duas faces largas das texturas originais e do modelo/estado, com rotação e espessura. Faces internas texturizadas derivadas das transições sólido/vazio; agora os modelos são inseridos diretamente antes do bake, com cuboides de espessura positiva e apenas a face interna. O modelo folha original é preservado se seu JSON divergir do vanilla. Desative apenas o visual com `-Dhtc.panelInteriorRendering=false`. Bordas conservadas nesta fase. Modelos não interpretáveis mantêm a forma vanilla.
- Vegetação vanilla: seleção experimental derivada dos modelos planos e do alfa das texturas (grade 32³), incluindo matos, samambaias, flores, mudas, raízes e vinhas com modelos compatíveis. Suporta estados e multipart simples, offset de posição e rotação. Não altera colisão física, escalada, folhas, blocos de terceiros ou renderização. Modelos não interpretáveis mantêm a seleção vanilla. Desative com `-Dhtc.precisePlants=false`.
- Ainda faltam colisão física de mobs, validação integral de ataques no servidor, sincronização exata da geometria no servidor, armaduras/camadas, fidelidade integral de combate e colisão física articulada do Ender Dragon, demais renderizadores especiais, demais entidades e formato físico da flecha.

**Não é uma release estável.** O usuário confirmou vários blocos no Fabric; o portão corrigido foi confirmado pelo usuário e não foi alterado nesta versão; o usuário também confirmou a geometria visual de panda, golem de ferro, porco, galinha, vaca, ovelha, cabra, zumbi, esqueleto e variantes, aldeão, vex, allay e Wither (com ressalvas de revestimento de cabeça nos humanoides). A correção de cabeças e a captura visual do dragão foram confirmadas pelo usuário. A aproximação de combate da 0.6.0 apresentou desalinhamento na comparação visual; a avaliação do modelo no servidor integrado da 0.6.1 ainda precisa de validação. A alteração permite pular cercas e pode mudar a contenção de animais. Instale a mesma versão em cliente e servidor; não use em servidores sem HTC. Para desativar o protótipo, inicie a JVM com `-Dhtc.preciseFences=false` em ambos os lados.

Desativação individual em ambos os lados: `-Dhtc.preciseWalls=false`, `-Dhtc.preciseGates=false`, `-Dhtc.preciseArrows=false`, `-Dhtc.preciseCreeper=false`. A última opção restaura apenas a caixa única do Creeper; desativar flechas restaura o fluxo completo vanilla.

Para desativar a integração do dragão, use `-Dhtc.preciseDragon=false` em ambos os lados; para restaurar o diagnóstico vanilla junto à captura visual, `-Dhtc.debugDragonVanilla=true`; nesse modo, `-Dhtc.debugDragonCombat=true` mostra a avaliação por tick em laranja. No modo padrão, `-Dhtc.debugDragonRendered=true` mostra o modelo interpolado em laranja. Para desativar apenas a captura do modelo cliente: `-Dhtc.renderedMobGeometry=false`. Para desativar os volumes de mobs: `-Dhtc.preciseMobs=false` em ambos os lados. Para desativar os recortes: `-Dhtc.preciseDoors=false` e `-Dhtc.preciseTrapdoors=false` em ambos os lados.

Validação relatada da 0.7.0: hitbox do dragão funcional; faces internas dos painéis ainda não apareciam. Validação relatada da 0.8.0: todas as portas e alçapões testados, exceto a porta de cerejeira com recorte parcial. A 0.8.1 remove a borda artificial na junção das metades da cerejeira e usa limiar alfa de cutout de 128 apenas nessa porta; teste pendente.

Correções 0.8.1: partículas de destruição de vegetação retornam à forma vanilla; seleção detalhada permanece. Gerador aceita cuboides e planos mistos, texturas animadas de 16 pixels de largura (união de quadros), estados de crescimento e alternativas de modelos (união conservadora). Lista ampliada: flores, pétalas, fungos, culturas, ganchos, tochas e alavancas. Modelos não suportados continuam vanilla; cobertura efetiva deve ser conferida no log. Folhas inalteradas.

Validação relatada após 0.9.0: demais partes da cerejeira validadas; restaram pixels na junção. A 0.9.1 consulta a máscara da outra metade e gera apenas as faces expostas entre as duas, sem fechar os vãos. Flores rasteiras: condições multipart com alternativas de quantidade e caules rotacionados a partir de coordenadas locais fora do bloco. Gancho: extrusão do anel pelo alfa, haste/base sólidas sem casca adicional, fio limitado ao bloco. Seleção apenas; folhas e partículas permanecem inalteradas. Teste no jogo pendente.

## 0.10.0-dev — seleção por faces e contenção

- Seleção experimental por interseção de raio com faces transformadas e máscara alfa (limiar 128). O hook de arestas do VoxelShape emite o contorno dos pixels no plano real, sem degraus de voxel quando o renderizador usa forAllEdges. A grade de caixas continua disponível como fallback; física dos novos blocos não é alterada. `-Dhtc.exactBlockRay=false` restaura a seleção pela grade.
- Lista ampliada: espinhos de enxofre, espeleotemas pontiagudos, ametista (todos os tamanhos), dripleaf, correntes de ferro/cobre, barras, escadas, velas, lanternas, vasos, hastes e outras plantas. Pitcher plant/crop: aceita superfícies que ultrapassam a célula, recortadas à célula proprietária. Cobertura efetiva depende dos modelos e do log de geração.
- Variantes aleatórias: interseção conservadora da grade, raycast exato somente se as faces coincidirem; se não houver interseção, fallback vanilla. Texturas animadas usam pixels presentes em todos os quadros. Não resolve ainda resource packs personalizados.
- Cercas, muros e portões fechados: redução da altura de colisão somente no contexto de jogador. Mobs e consultas sem entidade mantêm a barreira vanilla; portões abertos continuam transitáveis. Validação em jogo e nos três loaders pendente.

## 0.10.1-dev — contorno orientado e auditoria

- Contornos de planos de duas faces usam a posição real da câmera extraída pelo cliente 26.3. Elimina o verso espelhado do desenho sem alterar o raycast. Arestas coincidentes são deduplicadas; máscaras de camadas com mesmo plano/UV são unidas.
- Linha de armadilha e redstone: suporte a slots de textura com objeto `sprite` e condições multipart OR/AND. Inclui trilhos, teia, ovas de sapo, cacau, ovos, núcleo pesado, bolo, sensor solar, repetidor, comparador e alguns botões/placas de pressão. A seleção exata depende dos modelos gerados; não altera os gatilhos, redstone, escalada ou colisão física.
- A geração reutiliza a transformação afim de cada face e limita a iteração de sólidos à AABB transformada; dados inválidos isolam apenas o bloco afetado.
- O build grava `common/build/reports/htc/block-geometry-audit.txt` com todos os blockstates examinados, regras geradas, fallbacks e candidatos parciais para revisão. Não ativa automaticamente os candidatos. UV lock, modelos especiais, variantes aleatórias incompatíveis e resource packs continuam limitados.
- Validação do usuário na 0.10.0: gancho funcional nos três estados, inclusive fios conectados; preservada a geometria do gancho. Estalactite, plantas e outros blocos apresentaram contornos precisos com alguns versos desalinhados. Validação visual e compilação da 0.10.1 pendentes.

## 0.10.2-dev — revisão do registro 26.3

- Linha de armadilha: seleção reta de 2 × 2 pixels, centrada na altura visual de 1,5 px. Respeita as quatro conexões, incluindo o modelo isolado e a extensão de 12 px quando há um único braço. A textura, gancho e detecção da armadilha não são alterados.
- Inventário de referência dos 1286 IDs de `minecraft:block` (mcmeta 26.3-summary). A auditoria agora classifica cada ID, identifica divergências entre o registro e os blockstates do JAR, separa fallbacks parciais e preserva folhas, lajes, escadas, carpetes comuns e painéis de vidro.
- Novos candidatos explícitos (173 IDs): plantas em vasos, corais vivos/mortos, plantas aquáticas, mudas e arbustos da 26.3, variações de cobre, botões, placas, velas em bolos, fungo de prateleira, hastes e mecanismos. A cobertura real depende da geração; não altera colisão física.
- Bambu: caule sólido independente da UV aleatória, folhas recortadas pelo alfa. Cuboides únicos em fallback sólido conservam faces afins exatas, inclusive tochas inclinadas; múltiplos cuboides usam a união voxel.
- Fallback de volume sólido apenas para famílias geométricas selecionadas, quando a leitura por alfa falha (botões, placas, tochas, bolo, ovos, núcleo pesado etc.). UV lock ortogonal para faces compatíveis; regiões UV parciais que exigem rotação e elementos com rotação própria continuam vanilla.
- O relatório anterior do usuário registrou 1288 blockstates, 123 blocos com regras, 705 regras e 18 blocos solicitados sem regras. Os dois blockstates extras em relação ao registro são investigados no novo relatório. Testes de geração e validação visual da 0.10.2 pendentes.

## 0.10.3-dev — auditoria e UV lock

- Auditoria da 0.10.2 enviada pelo usuário: 1.286 IDs do registro encontrados, 1.288 blockstates, 307 IDs com regras, 1.620 regras; sete fallbacks integrais. Os dois assets excedentes são molduras de entidades.
- UV lock ortogonal transforma também o recorte e o espelhamento da região UV. Alvos: trepadeiras, líquen, resina, veias de sculk e laterais do carpete de musgo pálido. Rotação de elemento combinada com UV lock continua não suportada.
- Base do suporte de poções e carpete de musgo pálido usam os volumes dos modelos, mantendo as demais partes por alfa. Planta do coro usa os volumes das partes conectadas/fechadas. Moldura do portal e estágio inicial do pitcher crop podem usar fallback sólido; estados sem geometria continuam vanilla.
- Mais 44 IDs candidatos: camas, prateleiras, caldeirões, bancada de rebolo, púlpito, andaime, fogueiras, raízes e outros. Camas, prateleiras, caldeirões, rebolo e púlpito usam união de cuboides do modelo. Não altera física, animação ou interação dos blocos.
- Relatório diferencia assets de entidade, blocos de comportamento especial e geometrias vanilla preservadas. Modelos especiais, como baús e cabeças, continuam para revisão dedicada. Testes e geração no jogo pendentes.

## Desenvolvimento

JDK 25 e Gradle Wrapper. O novo compilador de painéis usa o JAR cliente vanilla 26.3 existente no cache Loom ou instalação padrão; não faz downloads extras. Se não localizar, passe `-PhtcAssetsJar="caminho/do/cliente.jar"` no build/runClient. Os arquivos de colisão, máscara alfa do dragão, seleção de vegetação e modelos de painéis modificados são incluídos nos JARs dos três loaders. O servidor não precisa das texturas. `:common:check` executa testes sintéticos sem o JAR do jogo. Execute:

```sh
./gradlew :common:check --configure-on-demand
./gradlew :fabric:build :neoforge:build :forge:build
./gradlew :fabric:runClient
./gradlew :neoforge:runClient
./gradlew :forge:runClient
```

Os JARs ficam em `<loader>/build/libs/`. Veja [arquitetura e validação](docs/ARQUITETURA.md).

`main` é reservada à base estável; `dev` recebe versões de desenvolvimento. Licença definitiva ainda a definir pelo autor.
