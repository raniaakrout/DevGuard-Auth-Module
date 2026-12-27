export const environment = {
  production: true,
  /**
   * URL du front AMI 1 pour la redirection post-login.
   * AMI 1 est une machine distante jointe via Tailscale.
   * Si vide, auth_guard redirige vers son dashboard interne.
   */
  ami1RedirectUrl: 'http://100.68.120.63:4200',
};
