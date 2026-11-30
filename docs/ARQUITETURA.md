# Arquitetura e validação

## Escopo
HTC é independente do HEU e do HPU. O núcleo usa coordenadas de modelos, sem física nativa externa. O protótipo utiliza dimensões tradicionais do modelo de cerca de madeira (poste 6–10, barras 7–9, alturas 6–9 e 12–15); confirmar os assets exatos do 26.3 no ambiente de desenvolvimento. Não é um leitor automático de modelos.

## Integração
`common/src/main/java` contém geometria pura. `common/src/minecraft` contém código e recursos comuns dependentes do jogo, compilados diretamente em cada loader. O Mixin intercepta CrossCollisionBlock.getCollisionShape e getShape apenas para cercas vanilla da lista explícita. As 16 formas são pré-calculadas; a decisão de ativar é fixa durante a execução para evitar inconsistências com caches vanilla.

As dependências e APIs são candidatas: Fabric usa as versões do HEU; NeoForge usa o MDK 26.3 (ModDevGradle); Forge usa ForgeGradle 7. Não há validação de build ou runtime concluída.

## Checklist
- Compilar cada JAR e abrir o jogo nos três loaders; confirmar aplicação do Mixin sem erros.
- Testar servidor dedicado nos três loaders; assegurar que nenhuma classe de cliente é carregada.
- Verificar altura, largura, barras e vãos em todos os 16 estados e com água.
- Confirmar formas durante inicialização e cache dos estados; verificar mudanças de conexão.
- Testar cercas de tijolos do Nether, vidraças e blocos de outros mods sem alterações.
- Testar seleção, projéteis, caminhada, saltos, animais e desativação por propriedade.
- Comparar comportamento e geometria com os assets originais 26.3; testar FPS/TPS.
- Antes de suportar multiplayer público, implementar negociação de versão/configuração e política de servidor.

## Próximas etapas
Geometria declarativa por estado de bloco, geração de formas de modelos oficiais com dados disponíveis no servidor, OBB para partes rotacionadas, hitboxes de entidades por articulação e animação determinística. Separar colisão física, seleção e ataques. Não derivar a física do resource pack arbitrário de um cliente; servidor é autoridade. Manter fallback vanilla quando a geometria não estiver implementada.
