# language: pt
Funcionalidade: Atendimento de requisições com alocação segura
  Para proteger o receptor e preservar o estoque
  Como central de regulação
  Quero atender requisições somente com estoque válido, compatível e roteirizável

  Cenário: Recusar incompatibilidade ABO/Rh sem alterar requisição ou estoque
    Dado uma requisição pendente para o receptor "O+" com volume 4
    E um lote doador "A+" com quantidade 4 e validade "valida"
    E existe uma rota entre origem e destino
    Quando solicitar atendimento com o lote
    Então a alocação deve ser recusada por incompatibilidade ABO ou Rh
    E a requisição permanece pendente e o lote mantém 4 unidades

  Cenário: Recusar bolsa vencida sem alterar requisição ou estoque
    Dado uma requisição pendente para o receptor "O+" com volume 4
    E um lote doador "O-" com quantidade 4 e validade "vencida"
    E existe uma rota entre origem e destino
    Quando solicitar atendimento com o lote
    Então a alocação deve ser recusada por estoque válido insuficiente
    E a requisição permanece pendente e o lote mantém 4 unidades

  Cenário: Atender com o volume integral e consumir estoque FEFO
    Dado uma requisição pendente para o receptor "O+" com volume 4
    E um lote doador "O-" com quantidade 6 e validade "valida"
    E existe uma rota entre origem e destino
    Quando solicitar atendimento com o lote
    Então a transferência deve ser criada e a requisição atendida
    E o lote deve manter 2 unidades

  Cenário: Falha de roteirização não consome estoque nem atende requisição
    Dado uma requisição pendente para o receptor "O+" com volume 4
    E um lote doador "O-" com quantidade 6 e validade "valida"
    Quando solicitar atendimento com o lote
    Então a alocação deve ser recusada por ausência de rota
    E a requisição permanece pendente e o lote mantém 6 unidades
