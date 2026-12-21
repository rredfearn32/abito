import { ApiProperty } from '@nestjs/swagger';
import { Streak } from '../types/Streak';
import { GoalType } from '@prisma/client';

export class GetAllGoalsResponseDto {
  @ApiProperty()
  id: string;

  @ApiProperty()
  title: string;

  @ApiProperty({ enum: GoalType, enumName: 'GoalType' })
  type: GoalType;

  @ApiProperty({ type: Streak, nullable: true })
  activeStreak: Streak | null;
}
