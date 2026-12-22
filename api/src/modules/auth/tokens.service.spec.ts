import { JwtService } from '@nestjs/jwt';
import { ConfigService } from '@nestjs/config';
import { RefreshTokensRepositoryClient } from '../../infrastructure/refresh-tokens.repository-client';
import { TokensService } from './tokens.service';

describe('TokensService', () => {
  describe('revoke', () => {
    const repository = { find: jest.fn(), revoke: jest.fn() };
    const service = new TokensService(
      repository as unknown as RefreshTokensRepositoryClient,
      {} as JwtService,
      {} as ConfigService,
    );

    beforeEach(() => jest.resetAllMocks());

    it('revokes an active token', async () => {
      repository.find.mockResolvedValue({ revokedAt: null });

      await service.revoke('token');

      expect(repository.revoke).toHaveBeenCalledWith('token');
    });

    it('does nothing when the token is unknown', async () => {
      repository.find.mockResolvedValue(null);

      await service.revoke('token');

      expect(repository.revoke).not.toHaveBeenCalled();
    });

    it('does nothing when the token is already revoked', async () => {
      repository.find.mockResolvedValue({ revokedAt: new Date() });

      await service.revoke('token');

      expect(repository.revoke).not.toHaveBeenCalled();
    });
  });
});
