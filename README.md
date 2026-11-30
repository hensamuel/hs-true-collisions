# HS True Collisions (HTC)

**Colisões fiéis à geometria do Minecraft.**

Projeto independente para Minecraft Java 26.3, com Fabric, NeoForge e Forge como alvos nativos. Português brasileiro é o idioma prioritário.

## 0.2.0-dev — experimental

- Primeiro protótipo: cercas de madeira vanilla, com poste e duas barras por conexão; altura física de um bloco.
- Geometria compartilhada, cache de 16 combinações e integração por Mixin nos três loaders.
- Muros vanilla: colisão física usa a forma de seleção, incluindo conexões e alturas.
- Portões fechados: postes, barras e vãos, com rotação e estado em muro. Portões abertos mantêm o comportamento original.
- Flechas normais e espectrais: impacto contra entidades sem margem artificial; Creeper em repouso recebe seis volumes rotacionados para a detecção de impactos, inclusive perfuração. Não altera a caixa física ou o F3+B.
- Demais entidades, animação de pernas, tamanho físico da flecha, seleção de mobs e modelos de resource packs ainda não implementados.

**Não é uma release estável.** O usuário confirmou a cerca no Fabric; as novas funções e os demais loaders ainda precisam de validação. A alteração permite pular cercas e pode mudar a contenção de animais. Instale a mesma versão em cliente e servidor; não use em servidores sem HTC. Para desativar o protótipo, inicie a JVM com `-Dhtc.preciseFences=false` em ambos os lados.

Desativação individual em ambos os lados: `-Dhtc.preciseWalls=false`, `-Dhtc.preciseGates=false`, `-Dhtc.preciseArrows=false`, `-Dhtc.preciseCreeper=false`. A última opção restaura apenas a caixa única do Creeper; desativar flechas restaura o fluxo completo vanilla.

## Desenvolvimento

JDK 25 e Gradle Wrapper. Execute:

```sh
./gradlew :common:check --configure-on-demand
./gradlew :fabric:build :neoforge:build :forge:build
./gradlew :fabric:runClient
./gradlew :neoforge:runClient
./gradlew :forge:runClient
```

Os JARs ficam em `<loader>/build/libs/`. Veja [arquitetura e validação](docs/ARQUITETURA.md).

`main` é reservada à base estável; `dev` recebe versões de desenvolvimento. Licença definitiva ainda a definir pelo autor.
