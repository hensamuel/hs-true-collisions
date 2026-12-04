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

## 0.2.0-dev
A cerca foi validada pelo usuário no Fabric. Muros reutilizam o contorno do jogo; portões fechados usam cinco caixas em quatro combinações de eixo/altura, derivadas do modelo tradicional (validar assets 26.3). Portões abertos não mudam. A interceptação de ProjectileUtil trata flechas normais e espectrais, inclusive perfurantes, preservando a lista de candidatos e predicado vanilla; remove a tolerância de impacto e calcula interseções com um segmento limitado, sem alterar dano ou física de voo. O Creeper em repouso usa cabeça, tronco e quatro patas em volumes separados, escala e orientação de corpo/cabeça; movimento e dilatação retornam à AABB. A renderização pode divergir da pose do servidor. A caixa ampla vanilla continua sendo usada para encontrar candidatos, e F3+B ainda exibe a caixa original. Não é colisão física de mobs, nem um modelo volumétrico de flecha.

Referências de API/modelo consultadas: https://aldak0.ru/javadoc/26.3.x/net/minecraft/world/level/block/WallBlock.html ; https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/world/entity/projectile/projectileutil/ ; https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/model/monster/creeper/creepermodel/ ; https://mcasset.cloud/26.1-snapshot-8/assets/minecraft/models/block/template_fence_gate.json .

Testar portões em todas as direções, abertos/fechados e junto a muros; disparos contra vãos de cercas e portões, contra bordas dos mobs, Creeper parado/andando/inflando, flecha espectral e perfuração com múltiplos alvos e blocos à frente. Confirmar inicialização e carregamento dos mixins antes de testar os três loaders. Não modificar a caixa de movimento/pickup de flechas antes de validar a física de impacto.

## 0.3.0-dev — recortes por textura
O compilador em gradle/panel-geometry.gradle lê os blockstates, resolve herança de modelos e referências de textura, interpreta UV (incluindo espelhamento) e rotação ortogonal, e transforma pixels em caixas 3D que atravessam a espessura do painel. Só alfa zero nas duas faces largas produz buraco; alfa parcial continua sólido. Bordas externas preservadas de forma conservadora. Retângulos contíguos são fundidos e gravados em htc/panel-shapes.txt, usando apenas os assets vanilla da versão 26.3, em vez de ler resource packs de clientes. Nenhuma textura é redistribuída. O Mixin em getShape usa a geometria pré-calculada somente se a caixa envolvente coincide com o contorno vanilla; modelos não suportados preservam a forma original. Portas e alçapões são o primeiro uso da técnica; não é um voxelizador geral.

Teste sintético: transparência total/parcial, UV espelhado, retângulos sem sobreposição, rotações e chave de estado. Testar no jogo cada material com recortes, metades superior/inferior, quatro direções, dobradiças esquerda/direita, abertas/fechadas, alçapões altos/baixos, waterlogged e redstone. Atirar através de um vão e de uma região opaca; a física ainda utiliza a colisão de projétil do jogo e as alterações anteriores de impacto. Confirmar se o envelope gerado corresponde aos estados reais e se o número de variantes geradas é adequado. Ainda não validado com os assets reais nem no jogo. Fontes: https://mcasset.cloud/26.3/assets/minecraft/textures/block ; https://mappings.relativitymc.org/26.3/net/minecraft/block/DoorBlock.html ; https://aldak0.ru/javadoc/26.3.x/net/minecraft/world/level/block/TrapDoorBlock.html .

## 0.4.0-dev — portões e articulações
Corrige o retorno antecipado de FenceGateBlockMixin para portões abertos. Geometria de oito peças no estado aberto e cinco no fechado, com cache de 16 estados. Referência do modelo tradicional: https://mcasset.cloud/26.1/assets/minecraft/models/block/template_fence_gate_open.json ; conferir o modelo 26.3 e variantes especiais (como bambu) no jogo. Colisão física e seleção usam as mesmas caixas; centro permanece livre ao abrir.

MobGeometry é um núcleo independente do jogo, com pivôs e caixas orientadas por parte, interseção de segmento e identificação da primeira parte atingida. O adaptador de ProjectileUtil usa os estados de LivingEntity/Mob, escala, yaw de corpo/cabeça, pitch e WalkAnimationState para Creeper, zumbi, husk, esqueleto, stray, bogged e porco adultos. Pose de ataque do zumbi é aproximada. Esqueletos agressivos, bebês, montados, poses não em pé e Creeper inflado retornam à caixa vanilla. As fases de caminhada podem diferir no servidor e cliente; não há sincronização nova. A consulta de candidatos de flechas recebe margem adicional de 0,5 bloco, sem aumentar o volume de impacto; extremidades muito distantes ainda podem ficar fora da busca. Não altera armaduras, dano, movimento, seleção, F3+B ou colisões de contato. Referências de API: https://aldak0.ru/javadoc/26.3.x/net/minecraft/world/entity/WalkAnimationState.html ; https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/model/animal/pig/pigmodel/ . Dimensões são aproximações iniciais dos modelos adultos, não extração automática. Teste isolado cobre 16 estados, partes, vãos, escala, rotação, focinho e articulação. Validar no jogo o lado de abertura, passagem central, impacto nas bordas, flechas perfurantes, alvos andando e parados.
