import { ApiProperty } from '@nestjs/swagger';
import { GoalType } from '../../../../generated/prisma';

export class DeleteGoalResponseDto {
  @ApiProperty()
  id: string;

  @ApiProperty()
  title: string;

  @ApiProperty()
  type: GoalType;
}
