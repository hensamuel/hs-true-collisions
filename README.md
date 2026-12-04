# HS True Collisions (HTC)

**Colisões fiéis à geometria do Minecraft.**

Projeto independente para Minecraft Java 26.3, com Fabric, NeoForge e Forge como alvos nativos. Português brasileiro é o idioma prioritário.

## 0.4.1-dev — experimental

- Primeiro protótipo: cercas de madeira vanilla, com poste e duas barras por conexão; altura física de um bloco.
- Geometria compartilhada, cache de 16 combinações e integração por Mixin nos três loaders.
- Muros vanilla: colisão física usa a forma de seleção, incluindo conexões e alturas.
- Portões abertos e fechados: postes, folhas, barras e vãos, com 16 combinações de direção, abertura e encaixe no muro. Abertos têm colisão física vazia, igual ao vanilla, mas mantêm a seleção detalhada.
- Flechas normais e espectrais: impactos contra volumes orientados do Creeper, zumbi, husk, esqueleto, stray, bogged e porco adultos, com rotação de cabeça, escala e articulação experimental de caminhada. Perfuração, seleção por mira, ataques por raio e F3+B usam o mesmo núcleo; estados não suportados retornam à AABB.
- Portas e alçapões vanilla: recortes internos derivados do alfa das duas faces largas das texturas originais e do modelo/estado, com rotação e espessura. Sem alterar texturas ou renderização. Bordas conservadas nesta fase. Modelos não interpretáveis mantêm a forma vanilla.
- Ainda faltam colisão física de mobs, validação integral de ataques no servidor, poses especiais, armaduras, animações exatas, Ender Dragon, demais entidades e formato físico da flecha.

**Não é uma release estável.** O usuário confirmou vários blocos no Fabric; o portão aberto foi confirmado, mas bloqueava cavalos em passagens múltiplas; a correção e a nova integração de mobs precisam de validação no jogo. A alteração permite pular cercas e pode mudar a contenção de animais. Instale a mesma versão em cliente e servidor; não use em servidores sem HTC. Para desativar o protótipo, inicie a JVM com `-Dhtc.preciseFences=false` em ambos os lados.

Desativação individual em ambos os lados: `-Dhtc.preciseWalls=false`, `-Dhtc.preciseGates=false`, `-Dhtc.preciseArrows=false`, `-Dhtc.preciseCreeper=false`. A última opção restaura apenas a caixa única do Creeper; desativar flechas restaura o fluxo completo vanilla.

Para desativar os volumes de mobs: `-Dhtc.preciseMobs=false` em ambos os lados. Para desativar os recortes: `-Dhtc.preciseDoors=false` e `-Dhtc.preciseTrapdoors=false` em ambos os lados.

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
