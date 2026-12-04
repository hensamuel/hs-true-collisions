# HS True Collisions (HTC)

**Colisões fiéis à geometria do Minecraft.**

Projeto independente para Minecraft Java 26.3, com Fabric, NeoForge e Forge como alvos nativos. Português brasileiro é o idioma prioritário.

## 0.6.0-dev — experimental

- Primeiro protótipo: cercas de madeira vanilla, com poste e duas barras por conexão; altura física de um bloco.
- Geometria compartilhada, cache de 16 combinações e integração por Mixin nos três loaders.
- Muros vanilla: colisão física usa a forma de seleção, incluindo conexões e alturas.
- Portões abertos e fechados: postes, folhas, barras e vãos, com 16 combinações de direção, abertura e encaixe no muro. Abertos têm colisão física vazia, igual ao vanilla, mas mantêm a seleção detalhada.
- Captura experimental dos volumes do modelo base animado no cliente para mobs que usam LivingEntityRenderer, sem lista fixa: mira e F3+B utilizam os cubos visíveis, pivôs hierárquicos, rotação nos três eixos, escala e deformações reais. Inclui modelos de filhotes quando capturados. Cache local temporário; fallback para perfis anteriores.
- Cabeças de humanoides: exclui a peça decorativa hat e seus descendentes (incluindo a aba do chapéu de aldeões), mantendo nariz e outras partes anatômicas.
- Ender Dragon: mira cliente usa os volumes animados capturados e os encaminha aos oito alvos multipartes originais. Flechas e ataques por raio usam uma primeira aproximação articulada comum, independente do renderer, calculada no servidor. F3+B ciano = modelo visual, laranja = aproximação de combate local, verde = caixas vanilla preservadas para comparação e IA.
- Servidor e projéteis: perfis aproximados de Creeper, zumbi, husk, esqueleto, stray, bogged, porco, vaca, coguvaca, ovelha, galinha em terra e Enderman adultos; demais estados/mobs usam AABB. Nenhuma geometria enviada pelo cliente é aceita como autoridade.
- Portas e alçapões vanilla: recortes internos derivados do alfa das duas faces largas das texturas originais e do modelo/estado, com rotação e espessura. Sem alterar texturas ou renderização. Bordas conservadas nesta fase. Modelos não interpretáveis mantêm a forma vanilla.
- Ainda faltam colisão física de mobs, validação integral de ataques no servidor, sincronização exata da geometria no servidor, armaduras/camadas, fidelidade integral de combate e colisão física articulada do Ender Dragon, demais renderizadores especiais, demais entidades e formato físico da flecha.

**Não é uma release estável.** O usuário confirmou vários blocos no Fabric; o portão corrigido foi confirmado pelo usuário e não foi alterado nesta versão; o usuário também confirmou a geometria visual de panda, golem de ferro, porco, galinha, vaca, ovelha, cabra, zumbi, esqueleto e variantes, aldeão, vex, allay e Wither (com ressalvas de revestimento de cabeça nos humanoides). A correção de cabeças e a captura visual do dragão foram confirmadas pelo usuário. A integração de combate nova ainda precisa de validação. A alteração permite pular cercas e pode mudar a contenção de animais. Instale a mesma versão em cliente e servidor; não use em servidores sem HTC. Para desativar o protótipo, inicie a JVM com `-Dhtc.preciseFences=false` em ambos os lados.

Desativação individual em ambos os lados: `-Dhtc.preciseWalls=false`, `-Dhtc.preciseGates=false`, `-Dhtc.preciseArrows=false`, `-Dhtc.preciseCreeper=false`. A última opção restaura apenas a caixa única do Creeper; desativar flechas restaura o fluxo completo vanilla.

Para desativar a integração do dragão, use `-Dhtc.preciseDragon=false` em ambos os lados; para ocultar apenas o contorno laranja de diagnóstico, `-Dhtc.debugDragonCombat=false`. Para desativar apenas a captura do modelo cliente: `-Dhtc.renderedMobGeometry=false`. Para desativar os volumes de mobs: `-Dhtc.preciseMobs=false` em ambos os lados. Para desativar os recortes: `-Dhtc.preciseDoors=false` e `-Dhtc.preciseTrapdoors=false` em ambos os lados.

## Desenvolvimento

JDK 25 e Gradle Wrapper. O novo compilador de painéis usa o JAR cliente vanilla 26.3 existente no cache Loom ou instalação padrão; não faz downloads extras. Se não localizar, passe `-PhtcAssetsJar="caminho/do/cliente.jar"` no build/runClient. O arquivo gerado é incluído nos JARs dos três loaders e não exige texturas no servidor. `:common:check` executa testes sintéticos sem o JAR do jogo. Execute:

```sh
./gradlew :common:check --configure-on-demand
./gradlew :fabric:build :neoforge:build :forge:build
./gradlew :fabric:runClient
./gradlew :neoforge:runClient
./gradlew :forge:runClient
```

Os JARs ficam em `<loader>/build/libs/`. Veja [arquitetura e validação](docs/ARQUITETURA.md).

`main` é reservada à base estável; `dev` recebe versões de desenvolvimento. Licença definitiva ainda a definir pelo autor.
