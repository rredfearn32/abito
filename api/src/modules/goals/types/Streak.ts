import { ApiProperty } from '@nestjs/swagger';

export class Streak {
  @ApiProperty()
  id: string;

  @ApiProperty()
  createdAt: Date;

  @ApiProperty({ type: Date, nullable: true })
  updatedAt: Date | null;

  @ApiProperty()
  inProgress: boolean;

  @ApiProperty()
  goalId: string;
}
