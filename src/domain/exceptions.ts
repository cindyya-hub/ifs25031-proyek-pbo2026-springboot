export class DomainException extends Error {
  public readonly statusCode: number;
  public readonly code: string;

  constructor(message: string, statusCode = 400, code = 'DOMAIN_ERROR') {
    super(message);
    this.name = new.target.name;
    this.statusCode = statusCode;
    this.code = code;
  }
}

export class ValidationException extends DomainException {
  constructor(message: string) {
    super(message, 400, 'VALIDATION_ERROR');
  }
}

export class EntityNotFoundException extends DomainException {
  constructor(entity: string, identifier?: string | number) {
    const suffix = identifier !== undefined ? ` (${String(identifier)})` : '';
    super(`${entity} tidak ditemukan${suffix}.`, 404, 'ENTITY_NOT_FOUND');
  }
}

export class UnauthorizedException extends DomainException {
  constructor(message = 'Sesi tidak valid atau telah berakhir. Silakan login kembali.') {
    super(message, 401, 'UNAUTHORIZED');
  }
}

export class ForbiddenException extends DomainException {
  constructor(message = 'Anda tidak memiliki izin untuk mengakses sumber daya ini.') {
    super(message, 403, 'FORBIDDEN');
  }
}
