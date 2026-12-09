# language: pt
Funcionalidade: F5 — Abertura de conta

  @F5 @RN011
  Cenário: Novo cliente pode iniciar abertura sem consultar cadastros
    Dado que sou um novo cliente sem sessão autenticada
    Quando consulto as autorizações de abertura de conta
    Então posso incluir a solicitação sem buscar alterar ou excluir cadastros

  @F5 @RN001
  Cenário: Recusar CPF com dígitos incorretos
    Dado o CPF informado é "12345678900"
    Quando o cadastro é validado
    Então o CPF é rejeitado

  @F5 @RN002
  Cenário: Impedir cliente duplicado
    Dado já existe cliente com CPF "52998224725"
    Quando o cadastro é analisado
    Então o cadastro é recusado por "CPF já cadastrado"

  @F5 @RN003
  Cenário: Recusar um dia antes dos 18 anos
    Dado o nascimento informado é "2008-11-30"
    Quando o cadastro é validado em "2026-11-29"
    Então a idade é rejeitada

  @F5 @RN004
  Cenário: Exibir nome social preservando nome civil
    Dado o nome civil é "Maria Silva" e o social é "Lua Silva"
    Quando o cadastro é validado
    Então o nome exibido é "Lua Silva" e o civil permanece "Maria Silva"

  @F5 @RN005
  Cenário: Recusar município incompatível com CEP
    Dado o serviço de referências informa endereço incompatível
    Quando o cadastro é analisado
    Então o cadastro é recusado por "Endereço incompatível"

  @F5 @RN006
  Cenário: Exigir um contato principal de cada categoria
    Dado os dois telefones estão marcados como principais
    Quando o cadastro é validado
    Então os contatos são rejeitados

  @F5 @RN007
  Cenário: Recusar documento vencido
    Dado o documento vence em "2026-11-28"
    Quando o cadastro é analisado
    Então o cadastro é recusado por "Documento vencido"

  @F5 @RN007
  Cenário: Recusar anexo incompatível mesmo com CPF reaproveitado do cadastro
    Dado o verificador informa documento incompatível com o CPF
    Quando o cadastro é analisado
    Então o cadastro é recusado por "Documento incompatível"
    E a validação do anexo usa o CPF cadastral "52998224725"

  @F5 @RN008
  Cenário: Consultar ocupação vigente
    Dado a ocupação "999" não pertence à tabela vigente
    Quando o cadastro é analisado
    Então o cadastro é recusado por "Ocupação inválida"

  @F5 @RN009
  Cenário: Exigir versões vigentes dos dois aceites
    Dado o aceite usa a versão "2025.1" em vez de "2026.1"
    Quando o cadastro é analisado
    Então o cadastro é recusado por "Consentimento desatualizado"

  @F5 @RN010
  Cenário: Preservar recusa terminal
    Dado há restrição cadastral para o CPF
    Quando o cadastro é analisado e reenviado
    Então a solicitação permanece recusada e exige nova solicitação

  @F5 @RN011
  Cenário: Solicitar conta após aprovação
    Dado todos os dados foram validados pelos provedores
    Quando o cadastro é aprovado
    Então a solicitação aprovada aguarda a confirmação da criação de conta

  @F5 @RN012
  Cenário: Encaminhar qualificação para limites iniciais
    Dado a qualificação tem renda mensal de "3000.00"
    Quando o cadastro é aprovado
    Então a solicitação preserva a qualificação para definir limites iniciais


@RN011
Cenário: Abertura conjunta depende de todos os aceites
  Dado uma solicitação conjunta aprovada com dois titulares
  Quando apenas o solicitante aceita a cotitularidade
  Então a criação da conta ainda aguarda o outro titular
  Quando o outro titular aceita a cotitularidade
  Então todos os aceites da abertura estão registrados
