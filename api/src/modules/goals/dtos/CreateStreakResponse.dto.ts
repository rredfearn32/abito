import { ApiProperty } from '@nestjs/swagger';

export class CreateStreakResponseDto {
  @ApiProperty()
  id: string;

  @ApiProperty()
  createdAt: string;

  @ApiProperty({ type: String, nullable: true })
  updatedAt: string | null;

  @ApiProperty()
  inProgress: boolean;

  @ApiProperty()
  goalId: string;
}
