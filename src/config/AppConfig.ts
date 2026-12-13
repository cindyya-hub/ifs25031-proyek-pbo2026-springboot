import { GeminiAIAdapter } from '../adapter/geminiAIAdapter.ts';
import {
  PgDailyMenuRepository,
  PgMenuRepository,
  PgMenuSelectionRepository,
  PgSelectionPeriodRepository,
  PgStudentRepository,
  PgSystemSettingsRepository,
  PgUserRepository,
} from '../adapter/pgRepositories.ts';
import { HmacTokenService, ScryptPasswordHasher } from '../adapter/securityServices.ts';
import { createAuthMiddleware } from '../middleware/auth.ts';
import { AIInsightsUseCase } from '../usecase/AIInsightsUseCase.ts';
import { AuthUseCase } from '../usecase/AuthUseCase.ts';
import { DashboardStatsUseCase } from '../usecase/DashboardStatsUseCase.ts';
import { MenuUseCase } from '../usecase/MenuUseCase.ts';
import { SeedUseCase } from '../usecase/SeedUseCase.ts';
import { SelectionUseCase } from '../usecase/SelectionUseCase.ts';

export class AppConfig {
  public readonly userRepo = new PgUserRepository();
  public readonly studentRepo = new PgStudentRepository();
  public readonly menuRepo = new PgMenuRepository();
  public readonly dailyMenuRepo = new PgDailyMenuRepository();
  public readonly selectionPeriodRepo = new PgSelectionPeriodRepository();
  public readonly menuSelectionRepo = new PgMenuSelectionRepository();
  public readonly settingsRepo = new PgSystemSettingsRepository();
  public readonly aiAdapter = new GeminiAIAdapter();

  public readonly passwordHasher = new ScryptPasswordHasher();
  public readonly tokenService = new HmacTokenService(process.env['SESSION_SECRET']);

  public readonly authUseCase = new AuthUseCase(
    this.userRepo,
    this.studentRepo,
    this.passwordHasher,
    this.tokenService,
    () => process.env['ADMIN_PASSCODE'],
  );

  public readonly menuUseCase = new MenuUseCase(this.menuRepo, this.dailyMenuRepo);

  public readonly selectionUseCase = new SelectionUseCase(
    this.menuSelectionRepo,
    this.dailyMenuRepo,
    this.menuRepo,
    this.studentRepo,
    this.selectionPeriodRepo,
    this.settingsRepo,
  );

  public readonly dashboardStatsUseCase = new DashboardStatsUseCase(
    this.dailyMenuRepo,
    this.menuSelectionRepo,
    this.studentRepo,
    this.selectionUseCase,
  );

  public readonly aiInsightsUseCase = new AIInsightsUseCase(
    this.menuRepo,
    this.dailyMenuRepo,
    this.menuSelectionRepo,
    this.studentRepo,
    this.aiAdapter,
  );

  public readonly seedUseCase = new SeedUseCase(
    this.menuRepo,
    this.dailyMenuRepo,
    this.userRepo,
    this.studentRepo,
    this.menuSelectionRepo,
    this.selectionPeriodRepo,
    this.settingsRepo,
    this.passwordHasher,
    () => process.env['ADMIN_PASSCODE'],
  );

  public readonly authMiddleware = createAuthMiddleware(this.authUseCase);
}
