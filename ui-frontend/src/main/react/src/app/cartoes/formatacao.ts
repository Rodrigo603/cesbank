const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const MESES = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez'];

/** Valores chegam do backend como número com 2 casas (BigDecimal serializado). */
export function formatarMoeda(valor: number | string): string {
  return moeda.format(Number(valor));
}

/** "2026-11-30" ou "2026-11-30T10:00:00" para "30/11/2026". */
export function formatarData(data: string): string {
  const [ano, mes, dia] = data.slice(0, 10).split('-');
  return `${dia}/${mes}/${ano}`;
}

/** Ciclo "2026-12" (mês de fechamento) para "dez/2026". */
export function formatarCiclo(ciclo: string): string {
  const [ano, mes] = ciclo.split('-');
  return `${MESES[Number(mes) - 1]}/${ano}`;
}

/** Vencimento do ciclo: dia 10 do mês seguinte ao fechamento. */
export function vencimentoDoCiclo(ciclo: string): string {
  const [ano, mes] = ciclo.split('-').map(Number);
  const proximoMes = mes === 12 ? 1 : mes! + 1;
  const proximoAno = mes === 12 ? ano! + 1 : ano!;
  return `10/${String(proximoMes).padStart(2, '0')}/${proximoAno}`;
}

/** "2026-11-26T10:00:00" para "26/11/2026 10:00". */
export function formatarDataHora(momento: string): string {
  return `${formatarData(momento)} ${momento.slice(11, 16)}`;
}
