export function exibirData(data: string) {
  return new Intl.DateTimeFormat('pt-BR', { timeZone: 'UTC' }).format(
    new Date(`${data}T00:00:00Z`),
  );
}

export function exibirValor(valor: string) {
  const [inteiro = '0', centavos = '00'] = valor.split('.');
  return `R$ ${new Intl.NumberFormat('pt-BR').format(BigInt(inteiro))},${centavos}`;
}
