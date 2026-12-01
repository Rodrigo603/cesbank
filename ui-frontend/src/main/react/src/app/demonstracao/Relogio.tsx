import { queryOptions, useMutation, useQuery } from '@tanstack/react-query';
import {
  chamarApi,
  chaveAutenticacao,
  clienteConsultas,
  mensagemErro,
  useNotificacoes,
} from '../../d5';
import { formatarData } from '../cartoes/formatacao';
import estilos from './relogio.module.css';

interface RelogioRecurso {
  agora: string;
  diasAvancados: number;
}

const CAMINHO = '/backend/demonstracao/relogio';

export const consultaRelogio = queryOptions({
  queryKey: ['demonstracao', 'relogio'],
  queryFn: ({ signal }) => chamarApi<RelogioRecurso>(CAMINHO, { signal }),
  retry: false,
});

/** Ao mudar a data, as telas recalculam ciclos, prazos e situações. */
function atualizarTelas() {
  return clienteConsultas.invalidateQueries({
    predicate: (consulta) => consulta.queryKey[0] !== chaveAutenticacao[0],
  });
}

/**
 * Relógio da demonstração, como o do protótipo: avança dias para mostrar fechamentos, prazos e
 * vencimentos. Só anda para a frente, porque uma fatura fechada não volta a ficar aberta.
 */
export function Relogio() {
  const { data } = useQuery(consultaRelogio);
  const { publicar } = useNotificacoes();

  const avancar = useMutation({
    mutationFn: (dias: number) =>
      chamarApi<RelogioRecurso>(`${CAMINHO}/avancar`, { method: 'POST', corpo: { dias } }),
    onSuccess: atualizarTelas,
    onError: (erro) => publicar('erro', mensagemErro(erro)),
  });

  if (!data) {
    return null;
  }
  const ocupado = avancar.isPending;

  return (
    <section className={estilos['relogio']} aria-label="Relógio da demonstração">
      <span>
        Relógio da demonstração: hoje é <strong>{formatarData(data.agora)}</strong>
        {data.diasAvancados > 0 && ` (${data.diasAvancados} dias à frente)`}
      </span>
      <div className={estilos['botoes']}>
        {[1, 5, 10, 30].map((dias) => (
          <button key={dias} type="button" disabled={ocupado} onClick={() => avancar.mutate(dias)}>
            +{dias} {dias === 1 ? 'dia' : 'dias'}
          </button>
        ))}
      </div>
    </section>
  );
}
