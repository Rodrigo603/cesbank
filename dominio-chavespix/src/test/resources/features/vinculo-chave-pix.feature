# language: pt
Funcionalidade: Cadastro e manutenção de chaves Pix (F001)
  Como titular de conta bancária
  Quero cadastrar, consultar e excluir chaves Pix
  Para receber transferências e manter meu histórico de vínculos

  Contexto:
    Dado que a conta do cliente está ativa, aberta e com identificação validada
    E que as consultas cadastrais e do DICT estão disponíveis

  Cenário: Cadastrar e-mail em conta PF após confirmar posse
    Dado uma conta PF com 0 chaves ativas
    E que o e-mail "cliente@cesbank.com" está regular e não possui vínculo ativo no DICT
    Quando o titular solicita cadastrar o e-mail com motivo "SOLICITADO_PELO_USUARIO" e requestId "6c6496e7-d78f-4f66-87d1-fbfc7a508c1d"
    Então o vínculo fica pendente de confirmação
    E o sistema envia um código numérico de 6 dígitos para o e-mail
    Quando o titular confirma o código válido antes da expiração
    Então o vínculo do e-mail "cliente@cesbank.com" fica ATIVO

  Cenário: Normalizar e-mail para letras minúsculas
    Dado uma conta PJ com 0 chaves ativas
    E que "Financeiro@Cesbank.com" pertence ao titular e está livre no DICT
    Quando o titular cadastra esse e-mail com motivo "SOLICITADO_PELO_USUARIO"
    Então o valor canônico do e-mail é "financeiro@cesbank.com"
    E o vínculo fica pendente até a confirmação de posse

  Esquema do Cenário: Recusar e-mail fora do formato
    Dado uma conta PF com 0 chaves ativas
    Quando o titular tenta cadastrar o e-mail "<email>"
    Então o cadastro é recusado por formato inválido
    E nenhum vínculo ativo é criado

    Exemplos:
      | email                                                                                 |
      | cliente com espaço@cesbank.com                                                        |
      | cliente@                                                                           |
      | abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxy@a.com   |

  Cenário: Cadastrar CNPJ alfanumérico próprio em conta PJ sem OTP
    Dado uma conta PJ ativa cujo CNPJ regular do titular é "00000000000191"
    E que esse CNPJ não possui vínculo ativo no DICT
    Quando o titular solicita o cadastro com motivo "SOLICITADO_PELO_USUARIO" e requestId "351f6e5f-3384-43c5-9568-7c822b3dd77a"
    Então o vínculo CNPJ fica ATIVO imediatamente
    E nenhum OTP é enviado

  Cenário: Recusar CNPJ em conta PF
    Dado uma conta PF com documento regular
    Quando o titular tenta cadastrar um CNPJ
    Então o cadastro é recusado porque CNPJ só é elegível para conta PJ

  Cenário: Recusar CNPJ com dígitos verificadores incorretos
    Dado uma conta PJ com 0 chaves ativas
    Quando o titular tenta cadastrar o CNPJ alfanumérico "00000000000192"
    Então o cadastro é recusado por dígitos verificadores inválidos

  Cenário: Recusar CNPJ que não corresponde ao titular PJ
    Dado uma conta PJ cujo CNPJ regular do titular é "11222333000181"
    Quando o titular tenta cadastrar o CNPJ "00000000000191"
    Então o cadastro é recusado por divergência de titularidade

  Cenário: Recusar CPF que não corresponde ao titular
    Dado uma conta PF cujo CPF cadastral é "52998224725"
    Quando o titular tenta cadastrar a chave CPF "11144477735"
    Então o cadastro é recusado por divergência de titularidade

  Cenário: Validar posse de telefone E.164 antes de ativar
    Dado uma conta PF com 0 chaves ativas
    E que o telefone "+5581999998888" pertence ao titular e está livre no DICT
    Quando o titular solicita o cadastro com motivo "SOLICITADO_PELO_USUARIO"
    Então o vínculo fica pendente e um OTP é enviado ao telefone
    Quando o titular confirma o código válido antes da expiração
    Então o vínculo do telefone fica ATIVO

  Cenário: Recusar telefone fora do padrão E.164
    Dado uma conta PF com 0 chaves ativas
    Quando o titular tenta cadastrar o telefone "81999998888"
    Então o cadastro é recusado por formato inválido

  Cenário: Gerar chave aleatória UUID v4 no sistema
    Dado uma conta PF com 0 chaves ativas
    Quando o titular solicita uma chave aleatória sem informar seu valor
    Então o sistema gera um valor UUID versão 4 livre no DICT
    E ativa o vínculo sem enviar OTP

  Cenário: Recusar chave já vinculada globalmente
    Dado uma conta PF com 0 chaves ativas
    E que o e-mail "cliente@cesbank.com" possui vínculo ativo para outra conta no DICT
    Quando o titular solicita cadastrar esse e-mail
    Então o cadastro é recusado com o erro "ChaveJaExiste"

  Esquema do Cenário: Respeitar o limite simultâneo por tipo de conta
    Dado uma conta <tipo> com <quantidade> chaves ativas
    Quando o titular tenta cadastrar uma chave válida e confirmada
    Então o cadastro é recusado por limite de <limite> chaves ativas

    Exemplos:
      | tipo | quantidade | limite |
      | PF   | 5          | 5      |
      | PJ   | 20         | 20     |

  Cenário: Repetir cadastro idempotente sem criar outro vínculo
    Dado uma conta PJ com 0 chaves ativas
    E uma requisição de cadastro válida com requestId UUID v4 "351f6e5f-3384-43c5-9568-7c822b3dd77a"
    Quando a mesma requisição é enviada novamente
    Então o sistema devolve o resultado original
    E existe somente um vínculo e um registro de auditoria para a requisição

  Cenário: Recusar motivo de operação não permitido
    Dado uma conta PF com 0 chaves ativas
    Quando o titular solicita cadastrar uma chave com motivo "OUTRO"
    Então o cadastro é recusado por motivo inválido

  Cenário: Somente o titular pode excluir uma chave
    Dado uma chave ATIVA vinculada à conta de outro cliente
    Quando o cliente autenticado solicita excluir a chave com motivo "SOLICITADO_PELO_USUARIO"
    Então a exclusão é recusada por falta de titularidade
    E o vínculo permanece ATIVO

  Cenário: Excluir chave preservando histórico e liberando novo cadastro
    Dado uma chave ATIVA vinculada à conta do titular
    Quando o titular a exclui com motivo "SOLICITADO_PELO_USUARIO" e requestId UUID v4
    Então o vínculo fica EXCLUÍDO e o motivo e instante são preservados
    E a chave fica livre para novo vínculo
    E uma repetição do requestId devolve o resultado original sem excluir novamente

  Cenário: Consultar chave de terceiro com dados mascarados
    Dado uma chave ATIVA de terceiro cujo nome é "Maria Souza de Oliveira"
    E cujo documento e conta possuem dados completos no provedor
    Quando o cliente consulta a chave
    Então recebe nome e documento parcialmente mascarados
    E recebe instituição e tipo de conta
    Mas nunca recebe o número completo da conta

  Cenário: Não revelar dados para chave sem vínculo ativo
    Dado uma chave sem vínculo ativo no DICT
    Quando o cliente consulta a chave
    Então recebe resultado de chave não encontrada
    E nenhum dado do titular ou da conta é devolvido
