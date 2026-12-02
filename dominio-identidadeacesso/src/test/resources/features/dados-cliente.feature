# language: pt
Funcionalidade: Dados cadastrais, senha e contatos (F006)
  Como cliente autenticado
  Quero consultar e atualizar meus dados permitidos
  Para manter minha conta segura

  Cenário: Recusar senha atual incorreta
    Dado uma credencial ativa com senha vigente
    Quando o cliente informa a senha atual incorreta e uma nova senha válida
    Então a senha vigente permanece inalterada

  Cenário: Recusar nova senha fora da política
    Dado uma credencial ativa com senha vigente
    Quando o cliente informa a senha atual correta e uma nova senha inválida
    Então a alteração de senha é recusada

  Cenário: Impedir reuso das últimas senhas
    Dado uma credencial com histórico de senhas anteriores
    Quando o cliente tenta reutilizar uma senha anterior
    Então a alteração de senha é recusada

  Cenário: Armazenar somente resumo e sal
    Dado uma credencial ativa com senha vigente
    Quando o cliente altera a senha com dados válidos
    Então a credencial não contém a senha em texto claro
    E o histórico registra somente resumo e sal

  Cenário: Manter contato anterior até confirmação
    Dado um cliente com e-mail principal confirmado
    Quando o cliente solicita novo e-mail
    Então o e-mail anterior continua vigente
    Quando confirma o código do novo e-mail
    Então o novo e-mail passa a ser vigente

  Cenário: Impedir alteração direta de dados civis
    Dado um cliente com CPF, nascimento e nome civil
    Quando o cliente tenta alterar um dado civil
    Então a alteração direta é recusada

  Cenário: Auditar alterações
    Dado uma credencial ativa com senha vigente
    Quando o cliente altera a senha com dados válidos
    Então a auditoria registra canal, instante e valor anterior mascarado
