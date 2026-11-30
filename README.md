# HS True Collisions (HTC)

**Colisões fiéis à geometria do Minecraft.**

Projeto independente para Minecraft Java 26.3, com Fabric, NeoForge e Forge como alvos nativos. Português brasileiro é o idioma prioritário.

## 0.1.0-dev — experimental

- Primeiro protótipo: cercas de madeira vanilla, com poste e duas barras por conexão; altura física de um bloco.
- Geometria compartilhada, cache de 16 combinações e integração por Mixin nos três loaders.
- Sem modificações nas demais colisões. Ainda não há suporte a entidades, geometria rotacionada, modelos de resource packs ou sincronização de versões multiplayer.

**Não é uma release estável.** Os builds e a execução no jogo ainda precisam ser validados. A alteração permite pular cercas e pode mudar a contenção de animais. Instale a mesma versão em cliente e servidor; não use em servidores sem HTC. Para desativar o protótipo, inicie a JVM com `-Dhtc.preciseFences=false` em ambos os lados.

## Desenvolvimento

JDK 25 e Gradle Wrapper. Execute:

```sh
./gradlew :common:check
./gradlew :fabric:build :neoforge:build :forge:build
./gradlew :fabric:runClient
./gradlew :neoforge:runClient
./gradlew :forge:runClient
```

Os JARs ficam em `<loader>/build/libs/`. Veja [arquitetura e validação](docs/ARQUITETURA.md).

`main` é reservada à base estável; `dev` recebe versões de desenvolvimento. Licença definitiva ainda a definir pelo autor.
