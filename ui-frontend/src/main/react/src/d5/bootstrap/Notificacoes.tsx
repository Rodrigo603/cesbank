import { useNotificacoes } from '../NotificacoesProvider';
import { NotificacaoItem } from './NotificacaoItem';

export function Notificacoes() {
  const { notificacoes, remover } = useNotificacoes();

  if (notificacoes.length === 0) {
    return null;
  }
  return (
    <div className="cb-notificacoes" role="region" aria-label="Avisos">
      {notificacoes.map((notificacao) => (
        <NotificacaoItem key={notificacao.id} notificacao={notificacao} remover={remover} />
      ))}
    </div>
  );
}
