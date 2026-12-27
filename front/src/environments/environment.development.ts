export const environment = {
  production: false,
  /**
   * URL du front AMI 1 pour la redirection post-login.
   * Dev/integration: AMI 1 est distant, accessible via Tailscale.
   * Mettre '' pour garder le dashboard interne auth_guard.
   */
  ami1RedirectUrl: 'http://100.68.120.63:4200',
};
