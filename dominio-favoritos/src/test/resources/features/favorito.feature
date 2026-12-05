# language: pt
Funcionalidade: F008 — Cadastro e edição de favoritos
  Contexto:
    Dado um cliente autenticado e um destino Pix existente

  @RN001 @RN003
  Cenário: Cadastro valida destino e registra titular
    Quando cadastro o favorito "João"
    Então o favorito registra o titular resolvido e está válido

  @RN001
  Cenário: Apelido obrigatório
    Quando tento cadastrar apelido vazio
    Então o cadastro é recusado

  @RN002
  Cenário: Apelido não se repete para o cliente
    Dado que já existe um favorito com o apelido informado
    Quando cadastro o favorito "  JOÃO  "
    Então o cadastro é recusado

  @RN003
  Cenário: Destino inexistente não é cadastrado
    Dado que o destino deixou de existir
    Quando cadastro o favorito "João"
    Então o cadastro é recusado

  @RN004
  Cenário: Destino não se repete com outro apelido
    Dado que já existe um favorito para a conta destinatária
    Quando cadastro o favorito "Outro apelido"
    Então o cadastro é recusado

  @RN005
  Cenário: Edição preserva dados usados em transferência anterior
    Dado um favorito cadastrado e utilizado
    Quando altero seu destino
    Então o retrato anterior permanece inalterado

  @RN006
  Cenário: Falha por destino inexistente invalida favorito
    Dado um favorito cadastrado e utilizado
    Quando a transferência falha por destino inexistente
    Então o favorito fica inválido e seu uso é impedido

  @RN006
  Cenário: Fluxo integrado registra a inexistência obtida no servidor
    Dado um favorito cadastrado e utilizado
    Quando a integração registra internamente a inexistência do destino
    Então o favorito fica inválido e seu uso é impedido

  @RN006
  Cenário: Revalidação explícita libera novo uso
    Dado um favorito inválido
    Quando revalido o favorito com destino existente
    Então o favorito registra o titular resolvido e está válido

  @RN007
  Cenário: Remoção preserva registro e impede novo uso
    Dado um favorito cadastrado e utilizado
    Quando removo o favorito
    Então o registro permanece removido e seu uso é impedido
