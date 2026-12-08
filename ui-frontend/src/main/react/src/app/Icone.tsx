const tracos = {
  inicio: 'M4 10.5 12 4l8 6.5V19a1 1 0 0 1-1 1h-4.5v-5.5h-5V20H5a1 1 0 0 1-1-1z',
  conta:
    'M4 7.5A2.5 2.5 0 0 1 6.5 5H18v3M4 7.5V17a2 2 0 0 0 2 2h13a1 1 0 0 0 1-1v-9a1 1 0 0 0-1-1H6.5A2.5 2.5 0 0 1 4 5.5M16.5 13.5h.01',
  transferencia: 'M4 8h14m0 0-3.5-3.5M18 8l-3.5 3.5M20 16H6m0 0 3.5-3.5M6 16l3.5 3.5',
  cartao: 'M3 7a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM3 10h18M7 15h4',
  fatura: 'M6 3h12v18l-3-2-3 2-3-2-3 2zM9 8h6M9 12h6M9 16h3',
  investimento: 'M4 19h16M5 15l4.5-4.5 3.5 3.5L20 7m0 0h-5m5 0v5',
  produto: 'M12 3 4 7v10l8 4 8-4V7zm0 0v18M4 7l8 4 8-4',
  contestacao:
    'M5 5h14a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1h-8l-5 4v-4H5a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1zm7 3v4m0 2.5h.01',
  atendimento:
    'M4 13v-1a8 8 0 0 1 16 0v1M4 13a2 2 0 0 1 2-2h1v6H6a2 2 0 0 1-2-2zm16 0a2 2 0 0 0-2-2h-1v6h1a2 2 0 0 0 2-2zm-3 4a4 4 0 0 1-4 3h-1',
  agendamento:
    'M5 6h14a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1zm-1 5h16M8 3v5m8-5v5',
  favorito: 'm12 4 2.4 5 5.4.6-4 3.8 1.1 5.4L12 16.1l-4.9 2.7 1.1-5.4-4-3.8 5.4-.6z',
  documento: 'M7 3h7l5 5v12a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zm7 0v5h5M9 13h6M9 17h6',
  sair: 'M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4M10 16l-4-4 4-4m-4 4h10',
} as const;

export type NomeIcone = keyof typeof tracos;

export function Icone({ nome, tamanho = 20 }: { nome: NomeIcone; tamanho?: number }) {
  return (
    <svg
      width={tamanho}
      height={tamanho}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <path d={tracos[nome]} />
    </svg>
  );
}

export function MarcaCesbank() {
  return (
    <svg className="cb-marca" viewBox="0 0 34 24" aria-hidden="true" focusable="false">
      <ellipse
        cx="17"
        cy="12"
        rx="16"
        ry="11"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.6"
      />
      <ellipse
        cx="17"
        cy="13.5"
        rx="9.5"
        ry="6.2"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.6"
      />
      <ellipse cx="17" cy="15" rx="3.6" ry="2.4" fill="currentColor" />
    </svg>
  );
}
