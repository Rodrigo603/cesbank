import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { chamarApi, clienteConsultas } from '../../../d5';
import { ContasConjuntas } from './ContasConjuntas';

vi.mock('../../../d5', async (original) => ({
  ...(await original<typeof import('../../../d5')>()),
  chamarApi: vi.fn(),
}));

it('exige consentimento explícito e envia somente o aceite do usuário atual', async () => {
  const dados = {
    cliente: '1',
    convites: [
      {
        identificador: '10',
        subtipo: 'CONJUNTA_SIMPLES',
        situacao: 'APROVADA',
        nomeSolicitante: 'Maria',
        titulares: ['1', '2'],
        aceites: ['2'],
        versaoTermos: 'v1',
        versaoPrivacidade: 'v2',
      },
    ],
    debitos: [],
    informacoes: { termosUso: 'Texto dos termos', privacidade: 'Texto da privacidade' },
  };
  clienteConsultas.setQueryData(['F5', 'conjuntas'], dados);
  vi.mocked(chamarApi).mockImplementation(async (_caminho, opcoes) =>
    opcoes?.method === 'POST' ? undefined : dados,
  );
  render(
    <QueryClientProvider client={clienteConsultas}>
      <MemoryRouter>
        <ContasConjuntas />
      </MemoryRouter>
    </QueryClientProvider>,
  );
  const aceitar = screen.getByRole('button', { name: 'Aceitar abertura' });
  expect(aceitar).toBeDisabled();
  expect(screen.getByText('1 de 2 aceites. Aguardando todos os titulares.')).toBeInTheDocument();
  fireEvent.click(screen.getByRole('checkbox'));
  fireEvent.click(aceitar);
  await waitFor(() =>
    expect(chamarApi).toHaveBeenCalledWith('/backend/cadastro/conta-conjunta/10/aceitar', {
      method: 'POST',
      corpo: {
        aceitouTermos: true,
        aceitouPrivacidade: true,
        versaoTermos: 'v1',
        versaoPrivacidade: 'v2',
      },
    }),
  );
  clienteConsultas.clear();
});
