# language: pt
Funcionalidade: F013 — Caixinhas com rendimento de 100% do CDI

  Contexto:
    Dado o CDI de "10.65" ao ano

  @RN001
  Cenário: Guardar dinheiro aumenta o saldo da caixinha
    Dado uma caixinha "Viagem" com meta de "5000.00" criada em "2026-01-05"
    Quando guardo "1000.00" na caixinha
    Então a caixinha fica com saldo de "1000.00" e rendimento de "0.00"

  @RN001
  Cenário: Nome acima de 40 caracteres é recusado
    Quando crio uma caixinha com nome de 41 caracteres
    Então a operação na caixinha é recusada com "O nome da caixinha deve ter até 40 caracteres"

  @RN002
  Cenário: Retirada acima do saldo é recusada
    Dado uma caixinha "Reserva" sem meta criada em "2026-01-05"
    E guardo "100.00" na caixinha
    Quando retiro "100.01" da caixinha
    Então a operação na caixinha é recusada com "SaldoCaixinhaInsuficiente"
    E a caixinha fica com saldo de "100.00" e rendimento de "0.00"

  @RN002
  Cenário: Retirada parcial reduz o saldo
    Dado uma caixinha "Reserva" sem meta criada em "2026-01-05"
    E guardo "500.00" na caixinha
    Quando retiro "200.00" da caixinha
    Então a caixinha fica com saldo de "300.00" e rendimento de "0.00"

  @RN003
  Cenário: Dia útil rende 100% do CDI diário
    Dado uma caixinha "Reserva" sem meta criada em "2026-01-05"
    E guardo "1000.00" na caixinha
    Quando apuro os rendimentos até "2026-01-06"
    Então a caixinha fica com saldo de "1000.40" e rendimento de "0.40"

  @RN003
  Cenário: Fim de semana não rende
    Dado uma caixinha "Reserva" sem meta criada em "2026-01-09"
    E guardo "1000.00" na caixinha
    Quando apuro os rendimentos até "2026-01-11"
    Então a caixinha fica com saldo de "1000.00" e rendimento de "0.00"

  @RN004
  Cenário: Encerrar devolve todo o saldo e bloqueia novos depósitos
    Dado uma caixinha "Viagem" sem meta criada em "2026-01-05"
    E guardo "250.00" na caixinha
    Quando encerro a caixinha
    Então são devolvidos "250.00" e a caixinha fica encerrada
    E guardar "10.00" na caixinha é recusado com "CaixinhaEncerrada"
