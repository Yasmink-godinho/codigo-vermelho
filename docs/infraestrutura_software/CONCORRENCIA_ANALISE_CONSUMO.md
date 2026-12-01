# AnÃ¡lise concorrente do consumo â€” Rota Vital / CÃ³digo Vermelho

## ðŸ“Œ Entrega 23/09
## ðŸ“Œ AtualizaÃ§Ã£o 1: 04/11
## ðŸ“Œ AtualizaÃ§Ã£o 2: 30/11

## 1. Justificativa

### OperaÃ§Ã£o escolhida

Painel descritivo US06: estatÃ­sticas agregadas de um histÃ³rico de consumo â€” soma, mÃ©dia, variÃ¢ncia, desvio padrÃ£o, coeficiente de variaÃ§Ã£o, mediana e percentil 95. Na escala nacional, Ã© um relatÃ³rio que pode atravessar milhÃµes de registros de hospitais, calculado sobre dados jÃ¡ carregados na camada de aplicaÃ§Ã£o.

### Candidatas avaliadas

| OperaÃ§Ã£o | Onde o tempo Ã© gasto | Big-O | ParticionÃ¡vel | DecisÃ£o |
|---|---|---|---|---|
| EstatÃ­sticas agregadas do histÃ³rico (inclui mediana e percentil 95) | CÃ¡lculo e ordenaÃ§Ã£o de dados em memÃ³ria (CPU) | O(n log n) | Sim, por ordenaÃ§Ã£o de fatias e merge | **Escolhida** |
| Cruzamento requisiÃ§Ãµes Ã— estoque | Depende do JOIN e dos Ã­ndices no banco | â€” | â€” | Descartada: gargalo Ã© a consulta SQL |
| OrdenaÃ§Ã£o de filas por prioridade | CPU | O(n log n) | Sim, por fatias e merge | Aplicada Ã  ordenaÃ§Ã£o dos valores para calcular mediana e percentil 95 |
| DetecÃ§Ã£o de duplicatas | Estrutura de hash global, sensÃ­vel a memÃ³ria | O(n) | Parcialmente | Descartada |
| ValidaÃ§Ãµes em lote | Trabalho por registro muito leve | O(n) | Sim | Descartada: risco de custo de coordenaÃ§Ã£o superar o ganho |

### Big-O e gargalo

- **Sequencial:** `Arrays.sort` ordena o vetor em O(n log n); uma passada calcula soma e soma dos quadrados em O(n). O vetor gerado ocupa O(n) de memÃ³ria.
- **Gargalo:** processamento. Os dados jÃ¡ estÃ£o na camada de aplicaÃ§Ã£o (gerados em memÃ³ria) e o tempo medido Ã© gasto calculando, sem esperar banco ou rede.
- **ParticionÃ¡vel:** a ordenaÃ§Ã£o Ã© dividida em fatias independentes, sem escrita compartilhada. As estatÃ­sticas parciais sÃ£o agregadas ao final; como as somas usam `long`, a agregaÃ§Ã£o Ã© exata e nÃ£o tem race condition. As fatias ordenadas sÃ£o combinadas por merge k-way.
- **Com p threads:** o custo de ordenaÃ§Ã£o das fatias Ã© aproximadamente O((n/p) log(n/p)); o merge sequencial custa O(n log p), alÃ©m da agregaÃ§Ã£o O(n).

## 2. O serviÃ§o

`GET /api/v1/analises/consumo`

| ParÃ¢metro | Valores | PadrÃ£o |
|---|---|---|
| `registros` | de 1 a 5.000.000 | `100000` |
| `modo` | `sequencial` ou `threads` | `sequencial` |
| `threads` | `2`, `4` ou `8` | `2` |

O pool de workers Ã© compartilhado e sua capacidade mÃ¡xima Ã© configurada por
`analise.thread-pool.size` em `application-dev.properties` (padrÃ£o: `8`). A
propriedade pode ser sobrescrita ao iniciar a aplicaÃ§Ã£o ou a suÃ­te. O parÃ¢metro
`threads` determina quantas fatias sÃ£o solicitadas; a resposta informa o nÃºmero
efetivo de workers, limitado pela capacidade configurada.

Exemplos:

```text
GET http://localhost:8080/api/v1/analises/consumo?registros=100000&modo=sequencial
GET http://localhost:8080/api/v1/analises/consumo?registros=1000000&modo=threads&threads=8
```

Resposta: `modo`, `threads` (workers efetivos), `registros`, `somaConsumo`, `media`, `variancia`, `desvioPadrao`, `coeficienteVariacao`, `mediana`, `percentil95` e `tempoProcessamentoNanos`.

Os dados sÃ£o sintÃ©ticos e determinÃ­sticos, entÃ£o todas as versÃµes processam exatamente a mesma entrada.

### Corretude

O teste `AnaliseConsumoServiceTest` compara todos os campos da resposta entre o modo sequencial e as solicitaÃ§Ãµes paralelas com 4 e 8 threads: soma, mÃ©dia, variÃ¢ncia, desvio padrÃ£o, coeficiente de variaÃ§Ã£o, mediana e percentil 95 sÃ£o verificados como idÃªnticos, confirmando a corretude dos resultados.

## 3. MediÃ§Ãµes

O teste `AnaliseConsumoServiceTest` mede o tempo total do mÃ©todo real com
`System.currentTimeMillis()` (marcas de inÃ­cio/fim) e `System.nanoTime()`
(duraÃ§Ã£o monotÃ´nica), alÃ©m do tempo interno retornado pelo serviÃ§o. O teste
separado `cargaIoSimuladaEscalaComMaisWorkers` mede uma carga sintÃ©tica de
80 tarefas com espera de 15 ms por tarefa, usando pools de 1, 4 e 8 workers,
uma rodada de aquecimento e trÃªs rodadas medidas. Essa simulaÃ§Ã£o demonstra o
benefÃ­cio de sobrepor espera bloqueante; nÃ£o altera o algoritmo de produÃ§Ã£o e
nÃ£o deve ser confundida com um benchmark CPU-bound da anÃ¡lise de consumo.
`FilaFefoIntegracaoTest` mede a consulta JPA/H2 e tambÃ©m nÃ£o representa um
benchmark concorrente.

Em cada repetiÃ§Ã£o da simulaÃ§Ã£o, o tempo Ã© medido com relÃ³gio monotÃ´nico. O uso
do processo Ã© calculado pela diferenÃ§a de CPU time do processo dividida pelo
tempo de parede e normalizada pelo nÃºmero de processadores lÃ³gicos disponÃ­veis.
O heap usado Ã© `Runtime.totalMemory() - Runtime.freeMemory()` ao fim da
repetiÃ§Ã£o; Ã© uma amostra do heap ocupado, nÃ£o o pico de memÃ³ria nem a memÃ³ria
total do processo. O resultado reporta a mediana do tempo e do heap e a mÃ©dia
dos percentuais de CPU das trÃªs repetiÃ§Ãµes. Esses valores sÃ£o medidas do teste
na mÃ¡quina em que ele foi executado, nÃ£o estimativas de produÃ§Ã£o.

### Como executar os cenÃ¡rios

No PowerShell, a partir de `backend`, execute:

```powershell
.\mvnw.cmd '-Dtest=AnaliseConsumoServiceTest' test
```

O teste cria pools independentes de 1, 4 e 8 workers para a simulaÃ§Ã£o; nÃ£o Ã©
necessÃ¡rio reiniciar o contexto Spring nem alterar `analise.thread-pool.size`.
As linhas `MEDICAO` e `MEDIANA` ficam em
`backend/target/surefire-reports/TEST-*.xml`. A mediÃ§Ã£o do serviÃ§o real permanece
separada e reflete a capacidade configurada no contexto.

### Resultados da carga I/O simulada

MediÃ§Ãµes de uma execuÃ§Ã£o do teste, com 80 tarefas, 15 ms de espera simulada por
tarefa, uma rodada de aquecimento e trÃªs repetiÃ§Ãµes medidas. Os tempos sÃ£o
medianas; CPU Ã© a mÃ©dia normalizada do tempo de CPU do processo e memÃ³ria Ã© a
mediana do heap ocupado ao fim das repetiÃ§Ãµes. Os valores foram medidos pelo
teste; nÃ£o foram extrapolados para a operaÃ§Ã£o de produÃ§Ã£o.

| CenÃ¡rio | NÂ° de Threads | Tempo Total (s) | Uso MÃ©dio de CPU (%) | MemÃ³ria (MB) |
|---|---:|---:|---:|---:|
| Simulada I/O â€” sequencial | 1 | 1,263 | 0,103 | 55,311 |
| Simulada I/O â€” concorrente 4t | 4 | 0,315 | 0,137 | 56,093 |
| Simulada I/O â€” concorrente 8t | 8 | 0,156 | 0,558 | 56,880 |

MediÃ§Ã£o local em JDK 25, com 12 processadores lÃ³gicos visÃ­veis Ã  JVM. Os valores
estÃ£o arredondados a trÃªs casas decimais; a CPU foi normalizada pelo total de
processadores lÃ³gicos e o heap usado foi coletado ao fim das repetiÃ§Ãµes. Os
valores variam com a mÃ¡quina e carga do sistema; em outra mÃ¡quina, execute a
suÃ­te novamente antes de substituir estes resultados.

EvidÃªncias visuais existentes de execuÃ§Ã£o da API e dos containers (nÃ£o sÃ£o
capturas de benchmark):

![Containers de API e banco em execuÃ§Ã£o](evidencias/imagens-evidencias/e1-compose-ps.png)

![API respondendo via HTTP](evidencias/imagens-evidencias/e1-api-ok.png)

## 4. AnÃ¡lise

Threads concorrentes permitem que vÃ¡rias tarefas estejam em andamento, mas nÃ£o
significam necessariamente que estejam executando ao mesmo tempo. O escalonador
do sistema operacional alterna as threads executÃ¡veis nos processadores lÃ³gicos;
essa troca de contexto salva e restaura estado de execuÃ§Ã£o e consome tempo de
CPU. Se houver mais workers prontos do que nÃºcleos disponÃ­veis, haverÃ¡ disputa
por CPU e mais trocas de contexto. Durante espera de I/O, uma thread bloqueada
cede o processador e outra pode avanÃ§ar; isso melhora o throughput ao sobrepor
esperas. A simulaÃ§Ã£o do teste representa esse caso com `Thread.sleep(15)`, nÃ£o
com uma chamada real de I/O.

Com vÃ¡rios nÃºcleos disponÃ­veis, fatias independentes podem executar
simultaneamente em nÃºcleos distintos. O limite de ganho depende do nÃºmero de
nÃºcleos fÃ­sicos/lÃ³gicos disponÃ­veis, do custo de criar e agendar tarefas, da
sincronizaÃ§Ã£o e da etapa sequencial de merge. Hyper-threading/SMT oferece
processadores lÃ³gicos, mas nÃ£o equivale a duplicar nÃºcleos fÃ­sicos. Por isso,
8 workers nÃ£o garantem ser mais rÃ¡pidos que 4: workers acima da capacidade
paralela Ãºtil podem aumentar a contenÃ§Ã£o, o custo de escalonamento e a pressÃ£o
de memÃ³ria.

O speedup foi calculado com os tempos medianos da mesma simulaÃ§Ã£o:
$S = T_1 / T_p$, onde $T_1$ Ã© o tempo total com um worker e $T_p$ Ã© o tempo com
$p$ workers. Para 4 workers, $S = 1,263 / 0,315 \approx 4,01$; para 8 workers,
$S = 1,263 / 0,156 \approx 8,08$. Ambos sÃ£o maiores que 1, e a sequÃªncia
observada foi $T_1 > T_4 > T_8$. O resultado Ã© coerente com a sobreposiÃ§Ã£o de
esperas independentes: a duraÃ§Ã£o de parede cai enquanto a CPU mÃ©dia permanece
abaixo de 1% da capacidade lÃ³gica total. NÃ£o Ã© evidÃªncia de aceleraÃ§Ã£o CPU-bound
por nÃºcleos nem um speedup medido no serviÃ§o de anÃ¡lise de produÃ§Ã£o. A
simulaÃ§Ã£o Ã© intencionalmente limitada a tarefas com espera bloqueante; para
medir paralelismo CPU-bound seriam necessÃ¡rios dados maiores/carga de CPU e uma
mediÃ§Ã£o especÃ­fica sem `sleep`.

A CPU e heap informados foram medidos pelo teste e se referem ao processo de
testes inteiro na janela medida. O aumento de heap usado com mais workers Ã© uma
observaÃ§Ã£o desta execuÃ§Ã£o, nÃ£o uma previsÃ£o do consumo em produÃ§Ã£o. Na
simulaÃ§Ã£o, a parcela serial inclui a submissÃ£o e coleta dos resultados; na
anÃ¡lise real, geraÃ§Ã£o dos dados e merge tambÃ©m compÃµem a parcela serial e
limitam o ganho conforme a Lei de Amdahl.

O processamento de uma fila FEFO Ã© uma operaÃ§Ã£o de consulta ao banco e sua
latÃªncia sofre influÃªncia de I/O, Ã­ndices, banco e transaÃ§Ã£o; nÃ£o deve ser
interpretada como a mediÃ§Ã£o CPU-bound da anÃ¡lise de consumo. O teste de
integraÃ§Ã£o registra o tempo da consulta, mas nÃ£o introduz paralelismo inexistente
na implementaÃ§Ã£o da fila.

Quando o volume e o custo por registro forem suficientemente altos, medir
repetidamente Ã© essencial para verificar se a reduÃ§Ã£o do tempo de CPU compensa a
coordenaÃ§Ã£o e a memÃ³ria adicional. Para cargas maiores ou relatÃ³rios fora da
requisiÃ§Ã£o sÃ­ncrona, o caminho de evoluÃ§Ã£o Ã© processar em lote com workers
escalÃ¡veis horizontalmente, particionados por hospital e perÃ­odo, e manter os
agregados prontos em cache ou em uma tabela atualizada periodicamente.

**ObservaÃ§Ã£o:** os resultados de speedup desta seÃ§Ã£o se referem exclusivamente Ã  carga I/O simulada no teste. NÃ£o devem ser confundidos com as mediÃ§Ãµes histÃ³ricas do algoritmo de anÃ¡lise, que inclui ordenaÃ§Ã£o por fatias e merge k-way para obter mediana e percentil 95. Uma comparaÃ§Ã£o vÃ¡lida de desempenho da operaÃ§Ã£o real exige medir novamente essa carga separadamente.
