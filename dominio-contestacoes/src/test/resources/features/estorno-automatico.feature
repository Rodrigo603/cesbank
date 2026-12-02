# language: pt
Funcionalidade: Estornar automaticamente a operação que falhou depois do débito (F012)
  Para não ficar sem o dinheiro quando uma operação falha no meio
  Como cliente do Cesbank
  Quero que o valor debitado volte sozinho à minha conta, sem precisar abrir contestação

  # RN009, RN010, RN012
  Cenário: A falha com débito e sem crédito é estornada com o motivo BE08 e o cliente é avisado
    Dado que a operação "E99999999202612011000Xyz99999999" debitou "150.00" da conta "0001-0007654321" do cliente "u" e falhou em "01/12/2026 10:00"
    E que o momento atual do estorno é "01/12/2026 11:00"
    Quando a rotina de estorno automático roda
    Então a operação "E99999999202612011000Xyz99999999" é estornada com o motivo "BE08", dentro do prazo que termina em "03/12/2026 10:00"
    E o cliente "u" é avisado com "Estorno automático de R$ 150,00 na sua conta: a operação E99999999202612011000Xyz99999999 falhou depois do débito (BE08)."

  # RN009, RN010
  Cenário: O estorno feito depois de 48 horas fica registrado fora do prazo
    Dado que a operação "E99999999202612011000Xyz99999999" debitou "150.00" da conta "0001-0007654321" do cliente "u" e falhou em "01/12/2026 10:00"
    E que o momento atual do estorno é "03/12/2026 10:01"
    Quando a rotina de estorno automático roda
    Então a operação "E99999999202612011000Xyz99999999" é estornada fora do prazo

  # RN010
  Cenário: Sem operações com falha, nada é estornado
    Dado que o momento atual do estorno é "01/12/2026 11:00"
    Quando a rotina de estorno automático roda
    Então nenhum estorno é feito
